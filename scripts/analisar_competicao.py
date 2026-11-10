"""Audita os eventos e produz estatísticas descritivas das campanhas Gold Miners."""
from pathlib import Path
import argparse,csv,hashlib,json,statistics
from collections import defaultdict,Counter

def read_matches(folder):
    validation=json.loads((folder/'validation.json').read_text(encoding='utf-8'))
    if validation['status']!='aprovado':raise AssertionError('Campanha não aprovada')
    return [json.loads(line) for line in (folder/'matches.jsonl').read_text(encoding='utf-8').splitlines()]

def audit(folder,matches):
    summaries={m['id']:m for m in matches};totals=defaultdict(Counter);rounds=defaultdict(set);delivered=defaultdict(set)
    active={};tasks={};hashes={};event_count=0
    for line in (folder/'events.jsonl').open(encoding='utf-8'):
        e=json.loads(line);mid=e['match'];event_count+=1
        if mid not in summaries:raise AssertionError('Evento de partida ausente')
        if e['type']=='action':
            agent=e['agent'];team=agent//4;key=(mid,e['round'])
            if agent in rounds[key]:raise AssertionError('Mais de uma ação no turno')
            rounds[key].add(agent);totals[(mid,team)]['actions']+=1
            totals[(mid,team)]['failures']+=not e['ok'];totals[(mid,team)]['waits']+=e['action']=='skip'
            if e['ore']>0:
                if e['ore'] in delivered[mid]:raise AssertionError('Item entregue duas vezes')
                delivered[mid].add(e['ore']);totals[(mid,team)]['value']+=e['value'];totals[(mid,team)]['items']+=1
            payload={k:v for k,v in e.items() if k!='match'}
            hashes.setdefault(mid,hashlib.sha256()).update(json.dumps(payload,sort_keys=True,separators=(',',':')).encode())
        elif e['type']=='reserved':
            key=(mid,e['agent']//4,e['ore'])
            if key in active:raise AssertionError('Reserva duplicada dentro da equipe')
            task=(mid,e['task']);active[key]=task;tasks[task]=key
        elif e['type'] in ('released','mission_delivery'):
            task=(mid,e['task']);key=tasks[task]
            if active.get(key)==task:active.pop(key)
        if e.get('norm')=='unknown':raise AssertionError('Estado normativo desconhecido')
    for mid,m in summaries.items():
        if m['conservation']!='ok':raise AssertionError('Conservação não confirmada')
        for r in range(m['rounds']):
            if rounds[(mid,r)]!=set(range(8)):raise AssertionError('Rodada incompleta')
        for side,t in enumerate(m['teams']):
            for field in ('actions','failures','waits','value','items'):
                if totals[(mid,side)][field]!=t[field]:raise AssertionError((mid,field))
            if t['actions']!=m['rounds']*4:raise AssertionError('Orçamento desigual')
            if t.get('norms') and (sum(t['norms'].values())!=t['moise_commitments'] or t['norms']['unknown']):
                raise AssertionError('Balanço de missões divergente')
    return {'matches':len(matches),'events':event_count,'actions':sum(t['actions'] for t in totals.values()),
            'status':'aprovado','action_sha256':{k:v.hexdigest() for k,v in hashes.items()}}

def describe(values):
    return {'n':len(values),'mean':statistics.mean(values),'sd':statistics.stdev(values) if len(values)>1 else 0,
            'median':statistics.median(values),'min':min(values),'max':max(values)}

def comparison(matches,a,b):
    rows=[m for m in matches if {t['strategy'] for t in m['teams']}=={a,b}]
    paired=defaultdict(list);data={a:[],b:[]}
    for m in rows:
        teams={t['strategy']:t for t in m['teams']}
        paired[(m['map'],m['seed'])].append(teams[b]['value']-teams[a]['value'])
        for name in (a,b):data[name].append((m,teams[name]))
    if any(len(d)!=2 for d in paired.values()):raise AssertionError('Par incompleto')
    pairs=[{'map':key[0],'seed':key[1],'delta':statistics.mean(values)} for key,values in sorted(paired.items())]
    strategies={}
    for name,values in data.items():
        s={}
        for field in ('value','items','failures','waits','board_calls','published_cells','packet_bytes','target_overlaps','reservations','expired','cancelled'):
            s[field]=describe([t[field] for m,t in values])
        s['efficiency']=describe([t['value']/t['actions'] for m,t in values])
        s['efficacy']=describe([min(t['value']/m['goal'],1) for m,t in values])
        s['goal_met']=sum(t['value']>=m['goal'] for m,t in values);s['n']=len(values)
        strategies[name]=s
    by_map=[]
    for map_name in ('aberto','gargalos','disputa'):
        item={'map':map_name,'paired_delta':describe([p['delta'] for p in pairs if p['map']==map_name])}
        for name in (a,b):item[name]=statistics.mean(t['value'] for m,t in data[name] if m['map']==map_name)
        by_map.append(item)
    return {'comparison':a+'-'+b,'matches':len(rows),'strategies':strategies,'paired_delta':describe([p['delta'] for p in pairs]),
            'pairs':pairs,'by_map':by_map,'wins':{a:sum(p['delta']<0 for p in pairs),b:sum(p['delta']>0 for p in pairs),'ties':sum(p['delta']==0 for p in pairs)}}

def run(root,output):
    output.mkdir(parents=True,exist_ok=True)
    main=read_matches(root/'principal');extension=read_matches(root/'extensao');repeat=read_matches(root/'replicacao')
    audits={name:audit(root/name,data) for name,data in [('principal',main),('extensao',extension),('replicacao',repeat)]}
    repeat_ok=all(audits['principal']['action_sha256'][m['id']]==audits['replicacao']['action_sha256'][m['id']] for m in repeat)
    if not repeat_ok:raise AssertionError('Replicação divergiu da sequência original de ações')
    identities=[]
    for map_name in ('aberto','gargalos','disputa'):
        for seed in range(1,11):
            key=f'principal-{map_name}-{seed}-S1S2-'
            identities.append(audits['principal']['action_sha256'][key+'0']==audits['principal']['action_sha256'][key+'1'])
    if not all(identities):raise AssertionError('S1 e S2 alteraram o comportamento sob condições iguais')
    norms=Counter();moise=Counter()
    for m in main:
        for t in m['teams']:
            if t['strategy']=='S2':
                norms.update(t['norms']);moise['commitments']+=t['moise_commitments'];moise['achievements']+=t['moise_achievements'];moise['physical_items']+=t['items']
    result={'principal':{'S0-S1':comparison(main,'S0','S1'),'S1-S2':comparison(main,'S1','S2')},
            'extensao':{'S0-S1':comparison(extension,'S0','S1'),'S1-S2':comparison(extension,'S1','S2')},
            'norms':dict(norms),'moise':dict(moise),'replication_identical':repeat_ok,'policy_identical_pairs':sum(identities),
            'runtime':{'wall_seconds':describe([m['wall_seconds'] for m in main]),'cpu_seconds':describe([m['cpu_seconds'] for m in main])},
            'audits':audits,'scope':'Estatística descritiva: pares por mapa e semente com duas orientações. Sem teste de significância.'}
    (output/'analysis.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    with (output/'teams.csv').open('w',encoding='utf-8',newline='') as f:
        keys=['series','id','map','seed','side','strategy','value','items','actions','efficiency','efficacy','goal_met','board_calls','packet_bytes','target_overlaps','expired','cancelled']
        writer=csv.DictWriter(f,fieldnames=keys);writer.writeheader()
        for series,matches in [('principal',main),('extensao',extension)]:
            for m in matches:
                for t in m['teams']:
                    record={key:t[key] for key in keys if key in t};record.update(series=series,id=m['id'],map=m['map'],seed=m['seed'],efficiency=t['value']/t['actions'],efficacy=min(t['value']/m['goal'],1),goal_met=t['value']>=m['goal']);writer.writerow(record)
    print(json.dumps({k:v for k,v in result.items() if k not in ('principal','extensao','audits')},ensure_ascii=False,indent=2))
    for series in ('principal','extensao'):
        for name,c in result[series].items():print(series,name,json.dumps({'paired_delta':c['paired_delta'],'by_map':c['by_map']},ensure_ascii=False))
    return result

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('campaign_root',type=Path);parser.add_argument('output',type=Path);args=parser.parse_args();run(args.campaign_root,args.output)
