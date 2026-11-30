"""Contrôles structurels du DOCX et des preuves, sans prétendre simuler la pagination Word."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib
from docx import Document
from docx.shared import Cm

root=Path(__file__).resolve().parents[1]
report=root/'docs/Rapport_Examen_Systemes_Distribues.docx'
doc=Document(report)
headings=[p.text for p in doc.paragraphs if p.style.name=='Heading 1']
assert len(headings)==11,headings
assert [h.split('.')[0] for h in headings]==[str(i) for i in range(1,12)]
for section in doc.sections:
    assert abs(section.page_width-Cm(21))<1000
    assert abs(section.page_height-Cm(29.7))<1000
assert len(doc.inline_shapes)>=12,'Figures manquantes'
text='\n'.join(p.text for p in doc.paragraphs)+'\n'+'\n'.join(c.text for t in doc.tables for r in t.rows for c in r.cells)
for word in ['ENSET Mohammedia','Université Hassan II de Casablanca','GLSID','Wahiba MOUSSAOUI','Pr Mohamed YOUSSFI','2026-2027']:
    assert word in text,word
with ZipFile(report) as archive:
    assert archive.testzip() is None
    assert len([name for name in archive.namelist() if name.startswith('word/media/')])>=12
proofs=root/'docs/screenshots'
for name in ['api-results.json','browser-results.json','frontend-forms.json','event-sourcing.json','analytics-restart.json','validation-boundaries.json']:
    value=json.loads((proofs/name).read_text(encoding='utf-8-sig'))
    assert value['success'],name
assert 'TEST Kafka REUSSI' in (proofs/'kafka-replay.txt').read_text(encoding='utf-8')
for name in ['architecture.png','architecture.svg','class-diagram.png','class-diagram.svg','class-diagram.mmd']:
    assert (root/'docs/diagrams'/name).exists(),name
result={'success':True,'numberedSections':len(headings),'format':'A4 pour toutes les sections','embeddedFigures':len(doc.inline_shapes),'zipIntegrity':'OK','coverInformation':'OK','actualTestEvidence':'OK','pagination':'Contrôle structurel uniquement ; la pagination dépend du logiciel Word utilisé.'}
layout_file=proofs/'word-layout.json'
if layout_file.exists():
    layout=json.loads(layout_file.read_text(encoding='utf-8-sig'))
    if layout['sha256']==hashlib.sha256(report.read_bytes()).hexdigest():
        assert 10<=layout['pages']<=15
        assert all(page['textCharacters']>0 or page['images']>0 for page in layout['details'])
        result['wordPages']=layout['pages']
        result['emptyPages']=0
        result['pagination']='Pagination réellement calculée dans Microsoft Word, liée au SHA-256 du DOCX livré.'
(proofs/'report-validation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2))
