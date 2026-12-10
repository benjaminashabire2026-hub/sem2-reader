from pathlib import Path
import re, subprocess
ROOT = Path("source_materials")
OUT = Path("app/src/main/assets/www/data/extracted_course_text.md")
OUT.parent.mkdir(parents=True, exist_ok=True)
parts = ["# BENJVMIN243 Semester 2 — Extracted course text\n",
         "> Extracted from original Botany and Biochemistry documents. Scanned-page OCR can contain recognition errors; consult the preserved original file for exact diagrams and formatting.\n"]
files = sorted(p for p in ROOT.rglob("*") if p.is_file()) if ROOT.exists() else []
for path in files:
    ext = path.suffix.lower()
    text = ""
    try:
        if ext == ".pdf":
            text = subprocess.run(["pdftotext", "-layout", str(path), "-"], capture_output=True, text=True, check=False).stdout
            if not text.strip():
                import tempfile
                with tempfile.TemporaryDirectory() as td:
                    prefix = str(Path(td) / "page")
                    subprocess.run(["pdftoppm", "-jpeg", "-scale-to", "1200", str(path), prefix], capture_output=True, check=True)
                    pages = []
                    for image in sorted(Path(td).glob("page-*.jpg")):
                        result = subprocess.run(["tesseract", str(image), "stdout", "-l", "eng", "--psm", "6"], capture_output=True, text=True, check=False)
                        pages.append(result.stdout)
                    text = "\n\n".join(pages)
        elif ext == ".pptx":
            from pptx import Presentation
            prs = Presentation(str(path))
            chunks = []
            for n, slide in enumerate(prs.slides, 1):
                vals = []
                for shape in slide.shapes:
                    if getattr(shape, "has_text_frame", False) and shape.text.strip():
                        vals.append(shape.text)
                    if getattr(shape, "has_table", False):
                        vals.extend(" | ".join(c.text for c in row.cells) for row in shape.table.rows)
                chunks.append(f"## Slide {n}\n" + "\n".join(vals))
            text = "\n\n".join(chunks)
        elif ext == ".docx":
            from docx import Document
            doc = Document(str(path))
            chunks = [p.text for p in doc.paragraphs if p.text.strip()]
            for table in doc.tables:
                chunks.extend(" | ".join(c.text for c in row.cells) for row in table.rows)
            text = "\n".join(chunks)
        elif ext in {".txt", ".md"}:
            text = path.read_text(errors="replace")
        else:
            continue
    except Exception as exc:
        text = f"[Extraction error: {type(exc).__name__}: {exc}]"
    text = re.sub(r"\n{3,}", "\n\n", text).strip()
    parts.append(f"\n\n---\n\n# {path.parent.name} — {path.name}\n\n{text or '[No text could be extracted; inspect the original file.]'}")
OUT.write_text("\n".join(parts), encoding="utf-8")
print(f"Extracted {len(files)} source files into {OUT} ({OUT.stat().st_size} bytes)")
