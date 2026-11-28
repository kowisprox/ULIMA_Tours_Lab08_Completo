"""Resumen de resultados reales de los XML, no estima cobertura."""
import sys
from pathlib import Path
from collections import Counter, defaultdict
import xml.etree.ElementTree as ET
root=Path(sys.argv[1]); names={'PoliticaCancelacion','RegistroClienteService','ReservaService','CalculadoraPrecio','GeneradorComprobante','ReporteVentas'}
for phase in ('inicial','final'):
    print(f'\n## {phase.capitalize()}')
    xml=root/phase/'jacoco/jacoco.xml'
    if xml.exists():
        print('| Clase | Líneas cubiertas | Ramas cubiertas |\n|---|---:|---:|')
        for c in ET.parse(xml).findall('.//class'):
            name=c.get('name').split('/')[-1]
            if name not in names: continue
            d={x.get('type'):x for x in c.findall('counter')}
            def ratio(k):
                x=d.get(k)
                if x is None:return '—'
                a,b=int(x.get('covered')),int(x.get('missed'));return f'{a}/{a+b}'
            print(f'| {name} | {ratio("LINE")} | {ratio("BRANCH")} |')
    for scope in ('CalculadoraPrecio','reportes','global'):
        xml=root/phase/f'pit-{scope}/mutations.xml'
        if not xml.exists():continue
        counts=defaultdict(Counter)
        for m in ET.parse(xml).getroot():
            name=m.findtext('mutatedClass').split('.')[-1]
            if name in names or '.reportes.' in m.findtext('mutatedClass'): counts[name][m.get('status')]+=1
        print(f'\n### PIT {scope}\n| Clase | Killed/total | Score | Otros estados |\n|---|---:|---:|---|')
        for name,d in sorted(counts.items()):
            n=sum(d.values()); k=d['KILLED']; print(f'| {name} | {k}/{n} | {100*k/n:.1f}% | '+', '.join(f'{s}: {v}' for s,v in d.items() if s!='KILLED')+' |')
