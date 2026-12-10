"""Escribe data/SHA256SUMS con el hash de cada archivo de data/ (CSV crudos).

Uso (desde la raíz del repositorio):   python analysis/sumas.py
Comprobar después (Git Bash):           cd data && sha256sum -c SHA256SUMS

Si alguien cambia un CSV a mano, su hash deja de coincidir: así se ve que los datos no se editaron.
"""

import hashlib
from pathlib import Path

DATOS = Path(__file__).resolve().parent.parent / "data"


def main() -> None:
    lineas = []
    for archivo in sorted(p for p in DATOS.rglob("*") if p.is_file() and p.name != "SHA256SUMS"):
        resumen = hashlib.sha256(archivo.read_bytes()).hexdigest()
        lineas.append(f"{resumen}  {archivo.relative_to(DATOS).as_posix()}")
    (DATOS / "SHA256SUMS").write_text("\n".join(lineas) + "\n", encoding="utf-8", newline="\n")
    print(f"data/SHA256SUMS: {len(lineas)} archivos")


if __name__ == "__main__":
    main()
