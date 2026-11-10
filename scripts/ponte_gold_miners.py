"""Verifica a ponte local JaCaMo-REST com contrafactual e contratos de mensagem."""
from pathlib import Path
import argparse
import json
import re
import subprocess
import time
import urllib.request
import urllib.parse
import urllib.error
import laboratorio
from competicao import manifest

ROOT=laboratorio.ROOT

class Client:
    def __init__(self,port):
        self.base=f'http://127.0.0.1:{port}'
        self.trace=[]
    def request(self,method,path,body=None,form=False):
        headers={'Accept':'application/json'}
        data=None
        if body is not None:
            headers['Content-Type']='application/x-www-form-urlencoded' if form else 'application/json'
            data=(urllib.parse.urlencode(body) if form else json.dumps(body)).encode()
        req=urllib.request.Request(self.base+path,data=data,headers=headers,method=method)
        with urllib.request.urlopen(req,timeout=8) as response:
            raw=response.read().decode()
            result=json.loads(raw) if raw.strip() else None
            self.trace.append({'method':method,'path':path,'request':body,'status':response.status,'response':result})
            return result
    def query(self,receiver,term):
        command=f'.term2string(Q,{json.dumps(term)}); .send({receiver},askOne,Q,R,2000)'
        answer=self.request('POST','/agents/ponte/command',{'c':command},True)
        if not isinstance(answer,dict) or 'R' not in answer:raise RuntimeError('Resposta sem correlação')
        return answer['R']
    def tell(self,term,mid):
        return self.request('POST','/agents/collector/inbox',{'performative':'tell','sender':'ponte','receiver':'collector','content':term,'msgId':mid})

def run_case(kind,output,port):
    output.mkdir(parents=True,exist_ok=False)
    generated=ROOT/'configuracoes/geradas';generated.mkdir(exist_ok=True)
    jcm=generated/f'bridge-{kind}.jcm'
    summary=(output/'result.json').as_posix()
    jcm.write_text('mas bridge_gold_miners {\nagent scout: bridge-scout.asl {\n focus: lab.arena\n}\n'
                   'agent collector: bridge-collector.asl {\n focus: lab.arena\n}\nagent ponte: bridge-client.asl\n'
                   f'workspace lab {{\n artifact arena: mining.contest.BridgeArena("{summary}")\n}}\n'
                   f'platform: mining.contest.LocalRest("--rest-port {port}")\n}}\n',encoding='utf-8')
    command,env=laboratorio.java_command('jacamo.infra.JaCaMoLauncher',[jcm.relative_to(ROOT).as_posix()])
    client=Client(port)
    with (output/'stdout.log').open('w',encoding='utf-8') as stdout,(output/'stderr.log').open('w',encoding='utf-8') as stderr:
        process=subprocess.Popen(command,cwd=ROOT,env=env,stdout=stdout,stderr=stderr,
                                 creationflags=subprocess.CREATE_NO_WINDOW if laboratorio.os.name=='nt' else 0)
        try:
            deadline=time.monotonic()+35
            while True:
                try:
                    agents=client.request('GET','/agents')
                    if all(name in agents for name in ('ponte','collector','scout')) and client.query('scout','ready')!='false':break
                except (urllib.error.URLError,TimeoutError,OSError):pass
                if process.poll() is not None or time.monotonic()>deadline:raise RuntimeError('JaCaMo-REST não iniciou')
                time.sleep(.15)
            discovery=client.query('scout','discovery(G,R,X,Y,S,C)')
            if not re.fullmatch(r'discovery\(ponte1,ore1,4,2,0,c1\)(?:\[.*\])?',discovery):
                raise RuntimeError('Descoberta não confirmada pelo explorador: '+str(discovery))
            term='discovery(ponte1,ore1,4,2,0,c1)'
            if kind=='wrong_match':term='discovery(antiga,ore1,4,2,0,c1)'
            if kind=='expired':term='discovery(ponte1,ore1,4,2,-10,c1)'
            if kind!='without_message':
                client.tell(term,'gold-miners-'+kind+'-1')
                check='checked(G,S,c1,A)'
                deadline=time.monotonic()+6
                while client.query('collector',check)=='false':
                    if time.monotonic()>deadline:raise RuntimeError('Mensagem recebida sem avaliação de contrato')
                    time.sleep(.05)
                if kind=='duplicate':
                    # Mesmo identificador de correlação com carga alterada: deve ser rejeitado.
                    client.tell('discovery(ponte1,ore1,5,2,0,c1)','gold-miners-duplicate-2')
                    deadline=time.monotonic()+6
                    while client.query('collector','checked(ponte1,0,c1,false)')=='false':
                        if time.monotonic()>deadline:raise RuntimeError('Duplicata não foi rejeitada')
                        time.sleep(.05)
            client.tell('begin_case','start-'+kind)
            code=process.wait(timeout=20)
            if code!=0:raise RuntimeError('Processo da ponte terminou com erro')
        finally:
            if process.poll() is None:
                process.terminate()
                try:process.wait(timeout=5)
                except subprocess.TimeoutExpired:process.kill();process.wait(timeout=5)
            (output/'http.json').write_text(json.dumps(client.trace,ensure_ascii=False,indent=2),encoding='utf-8')
    result=json.loads((output/'result.json').read_text(encoding='utf-8'))
    expected=1 if kind in ('valid','duplicate') else 0
    if result['delivered']!=expected or result['decisions']!=expected or result['actions']>10:
        raise AssertionError((kind,result))
    if kind=='duplicate' and result['duplicates']!=1:raise AssertionError('Faltou evidência de idempotência')
    if kind in ('wrong_match','expired') and result['rejected']!=1:raise AssertionError('Contrato não rejeitou a mensagem')
    logs=(output/'stderr.log').read_text(encoding='utf-8')+(output/'stdout.log').read_text(encoding='utf-8')
    if re.search(r'BRIDGE\|FAIL|SEVERE|Exception|Error parsing',logs):raise AssertionError('Erro na execução Jason')
    return {'case':kind,'status':'aprovado','delivered':result['delivered'],'actions':result['actions'],'received':result['received'],'rejected':result['rejected']}

def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('output',type=Path);parser.add_argument('--port',type=int,default=18871);parser.add_argument('--sem-compilar',action='store_true');args=parser.parse_args()
    if not args.sem_compilar:laboratorio.compile_project()
    output=args.output.resolve();output.mkdir(parents=True,exist_ok=False)
    results=[]
    for case in ('without_message','valid','duplicate','wrong_match','expired'):
        result=run_case(case,output/case,args.port);results.append(result);print(json.dumps(result,ensure_ascii=False))
    (output/'validation.json').write_text(json.dumps({'status':'aprovado','cases':results,'source_sha256':manifest(),
        'scope':'Transporte HTTP real, dois agentes Jason e ambiente CArtAgO local. Não é interoperabilidade entre plataformas AOP diferentes.'},ensure_ascii=False,indent=2),encoding='utf-8')

if __name__=='__main__':main()
