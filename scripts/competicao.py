"""Executa campanhas reais de oito agentes Jason no artefato CArtAgO."""
from pathlib import Path
import argparse
import csv
import hashlib
import json
import re
import subprocess
import time
from datetime import datetime, timezone
import laboratorio

ROOT = laboratorio.ROOT
COLUMNS = ['id','map','seed','rounds','goal','left','right','failure','omission','rich','multiple_depots','series']

def manifest():
    paths = [p for folder in ('src','scripts','configuracoes') for p in (ROOT/folder).rglob('*')
             if p.is_file() and p.suffix in ('.java','.asl','.xml','.npl','.py','.jcm') and 'geradas' not in p.parts]
    paths += [ROOT/'build.gradle',ROOT/'settings.gradle']
    return {p.relative_to(ROOT).as_posix():hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(paths)}

def write_campaign(path, *, pilot=False, extended=False, seeds=10, rounds=180):
    rows=[]
    pairs=[(0,1),(1,2)]
    for map_name in ('aberto','gargalos','disputa'):
        for seed in range(1,seeds+1):
            for pair in pairs:
                for side in (0,1):
                    left,right=pair if side==0 else pair[::-1]
                    series='extensao' if extended else 'principal'
                    rows.append([f'{series}-{map_name}-{seed}-S{pair[0]}S{pair[1]}-{side}',map_name,seed,rounds,12,left,right,
                                 0.05,0.03,str(extended).lower(),str(extended).lower(),series])
    if pilot:
        rows=[['piloto-S0S1','aberto',97,40,8,0,1,0.05,0.03,'false','false','piloto'],
              ['piloto-S1S2','gargalos',98,40,8,1,2,0.05,0.03,'false','false','piloto']]
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('w',encoding='utf-8',newline='') as f:
        writer=csv.writer(f);writer.writerow(COLUMNS);writer.writerows(rows)
    return len(rows)

def execute(campaign, output, *, timeout=1200, compile=True):
    campaign=Path(campaign).resolve();output=Path(output).resolve()
    if output.exists() and any(output.iterdir()):
        raise ValueError('Escolha uma pasta vazia para preservar a campanha anterior: '+str(output))
    output.mkdir(parents=True,exist_ok=True)
    if compile: laboratorio.compile_project()
    import shutil
    shutil.copy2(campaign,output/'campaign.csv')
    generated=ROOT/'configuracoes/geradas';generated.mkdir(parents=True,exist_ok=True)
    jcm=generated/('contest-'+output.name+'.jcm')
    agents='\n'.join(f'agent m{i}: contest-miner.asl {{\n focus: arena.world\n}}' for i in range(8))
    jcm.write_text('mas gold_miners_contest {\n'+agents+'\nworkspace arena {\nartifact world: mining.contest.ContestWorld("'+
                   campaign.as_posix()+'","'+output.as_posix()+'")\n}\n}\n',encoding='utf-8')
    sources=manifest()
    started=time.monotonic()
    code,expired,logs=laboratorio.run_java('jacamo.infra.JaCaMoLauncher',[jcm.relative_to(ROOT).as_posix()],output,seconds=timeout)
    matches=[json.loads(line) for line in (output/'matches.jsonl').read_text(encoding='utf-8').splitlines()] if (output/'matches.jsonl').exists() else []
    expected=list(csv.DictReader(campaign.open(encoding='utf-8')))
    errors=bool(re.search(r'CONTEST\|FAIL|Exception|SEVERE|Error parsing|Error creating|parse error',logs))
    unchanged=sources==manifest()
    ok=code==0 and not expired and not errors and unchanged and len(matches)==len(expected) and 'CONTEST|COMPLETE' in logs
    result={'status':'aprovado' if ok else 'falha','utc':datetime.now(timezone.utc).isoformat(),'wall_seconds':time.monotonic()-started,
            'process_code':code,'timed_out':expired,'expected_matches':len(expected),'completed_matches':len(matches),
            'source_sha256':sources,'sources_unchanged':unchanged,'campaign_sha256':hashlib.sha256(campaign.read_bytes()).hexdigest(),
            'runtime':{'java':21,'jacamo':'1.3.0','jason':'3.3.0','cartago':'3.1','moise':'1.1','npl':'0.6'}}
    (output/'validation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    if not ok: raise RuntimeError('Campanha não concluída corretamente. Veja '+str(output))
    print(f'COMPETICAO_APROVADA | partidas={len(matches)} | pasta={output}')
    return matches

def validate(output):
    laboratorio.compile_project()
    output=Path(output);output.mkdir(parents=True,exist_ok=True)
    code,expired,logs=laboratorio.run_java('mining.contest.ContestChecks',[],output,test=True,seconds=90)
    if code!=0 or expired or 'CONTEST_CHECKS|PASS' not in logs or re.search(r'Exception|SEVERE',logs):
        raise RuntimeError('Verificação falhou. Veja '+str(output))
    (output/'validation.json').write_text(json.dumps({'status':'aprovado','utc':datetime.now(timezone.utc).isoformat(),
        'checks':logs,'source_sha256':manifest()},ensure_ascii=False,indent=2),encoding='utf-8')
    print(logs)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    sub=parser.add_subparsers(dest='command',required=True)
    p=sub.add_parser('gerar');p.add_argument('campaign',type=Path);p.add_argument('--piloto',action='store_true');p.add_argument('--extensao',action='store_true');p.add_argument('--sementes',type=int,default=10);p.add_argument('--rodadas',type=int,default=180)
    p=sub.add_parser('executar');p.add_argument('campaign',type=Path);p.add_argument('output',type=Path);p.add_argument('--timeout',type=int,default=1200);p.add_argument('--sem-compilar',action='store_true')
    p=sub.add_parser('validar');p.add_argument('output',type=Path)
    args=parser.parse_args()
    if args.command=='gerar': print(write_campaign(args.campaign,pilot=args.piloto,extended=args.extensao,seeds=args.sementes,rounds=args.rodadas))
    elif args.command=='validar': validate(args.output)
    else: execute(args.campaign,args.output,timeout=args.timeout,compile=not args.sem_compilar)

if __name__=='__main__': main()
