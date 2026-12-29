"""Convierte la frase secreta FIRMA_ANDROID en la llave con la que se firman las aplicaciones.

Android solo actualiza una aplicación si la versión nueva lleva la misma firma. La llave no se guarda en
ningún sitio: se calcula en cada compilación a partir de la frase, y siempre sale la misma. Sin frase
(por ejemplo, al probar) se usa una llave de usar y tirar.
Uso: firma.py destino.p12   → escribe el .p12 y la clave de ese archivo en destino.txt
"""
import datetime, hashlib, os, secrets, sys
from cryptography import x509
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import BestAvailableEncryption, pkcs12

frase = os.environ.get("FIRMA_ANDROID", "").strip()
if frase and len(frase) < 30:
    sys.exit("La frase FIRMA_ANDROID es demasiado corta: hacen falta al menos 30 caracteres al azar.")
if not frase:
    print("::warning::Sin FIRMA_ANDROID: se firma con una llave de usar y tirar y no se publica nada.")
    frase = secrets.token_hex(32)
ORDEN = 0xFFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551  # orden de la curva P-256
semilla = hashlib.scrypt(frase.encode(), salt=b"salvagzpr/aplicaciones-android", n=2**17, r=8, p=1, maxmem=2**28, dklen=48)
llave = ec.derive_private_key(int.from_bytes(semilla, "big") % (ORDEN - 1) + 1, ec.SECP256R1())
nombre = x509.Name([x509.NameAttribute(x509.NameOID.COMMON_NAME, "salvagzpr")])
certificado = (x509.CertificateBuilder().subject_name(nombre).issuer_name(nombre).public_key(llave.public_key())
    .serial_number(1).not_valid_before(datetime.datetime(2026, 1, 1)).not_valid_after(datetime.datetime(2076, 1, 1))
    .sign(llave, hashes.SHA256(), ecdsa_deterministic=True))
clave = secrets.token_hex(24)
destino = sys.argv[1]
os.umask(0o077)
open(destino, "wb").write(pkcs12.serialize_key_and_certificates(b"app", llave, certificado, None, BestAvailableEncryption(clave.encode())))
open(destino[:-4] + ".txt", "w").write(clave)
# La huella es pública: va en assetlinks.json para que las aplicaciones se abran sin la barra de Chrome.
print("Huella:", certificado.fingerprint(hashes.SHA256()).hex(":").upper())
