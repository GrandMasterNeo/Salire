#!/usr/bin/env python3
"""Compile proposed constraint modules into one deterministic policy; not a puzzle generator."""
import json, hashlib, sys
from pathlib import Path
BASE=Path(__file__).resolve().parent

def normalize(shape):
    x0=min(x for x,y in shape); y0=min(y for x,y in shape)
    return tuple(sorted((x-x0,y-y0) for x,y in shape))
def orbit(shape):
    return {normalize([(s*x,t*y) if not swap else (s*y,t*x) for x,y in shape]) for s in (-1,1) for t in (-1,1) for swap in (False,True)}
def catalogue():
    fixed={((0,0),)}; result={}
    for n in range(1,6):
        families={min(orbit(s)) for s in fixed}
        result[str(n)]={'fixed_count':len(fixed),'free_count':len(families),'families':[{'canonical':s,'orientations':sorted(orbit(s))} for s in sorted(families)]}
        fixed={normalize(set(s)|{(x+dx,y+dy)}) for s in fixed for x,y in s for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)] if (x+dx,y+dy) not in s}
    return result

def compile_policy():
    modules={}
    for path in sorted((BASE/'constraints').glob('*.json')):
        d=json.loads(path.read_text()); name=d['module']
        if d['schema_version']!=1 or name!=path.stem or name in modules: raise ValueError(path)
        modules[name]=d
    expected=[f'{i:02d}_{s}' for i,s in enumerate(['domain','randomness','geometry','arithmetic','uniqueness','inference','difficulty','yield','feedback','budgets','storage','validation'],1)]
    if list(modules)!=expected: raise ValueError('Unexpected/missing modules')
    d=modules['01_domain']; g=modules['03_geometry']; u=modules['05_uniqueness']; f=modules['09_feedback']; st=modules['11_storage']; tiers=modules['07_difficulty']['tiers']
    if len(set(d['domain']))!=d['board_size'] or not d['decimal_only']: raise ValueError('Invalid domain')
    if d['singleton_range']!=[3,7] or d['cage_repeat_cap_scope']!='generation_only_unless_explicitly_disclosed_as_player_rule': raise ValueError('Domain safeguards changed')
    if set(g['size_weights_by_tier'])!=set(tiers) or any(len(v)!=4 or any(x<0 for x in v) or sum(v)!=100 for v in g['size_weights_by_tier'].values()): raise ValueError('Invalid cage weights')
    if u['accept']!=['UNIQUE'] or f['persistent'] or any(st[k] for k in ['persist_solution','persist_seed','persist_rejected_candidates','persist_ledger','persist_diagnostic_metrics','network','telemetry']): raise ValueError('Safety invariant violated')
    c=catalogue()
    if [v['fixed_count'] for v in c.values()]!=g['expected_fixed_counts'] or [v['free_count'] for v in c.values()]!=g['expected_free_counts']: raise ValueError('Shape counts mismatch')
    policy={'policy_version':2,'status':'experimental_spec_not_production_engine','modules':modules,'shape_catalogue':c,'execution_order':['seed','latin_square','geometry','arithmetic','public_validation','independent_uniqueness','strict_deduction','difficulty_and_yield','accept_or_repair','persist_puzzle_only']}
    canonical=json.dumps(policy,sort_keys=True,separators=(',',':'),ensure_ascii=False).encode()
    policy['sha256']=hashlib.sha256(canonical).hexdigest()
    return policy
if __name__=='__main__':
    out=BASE/'compiled-policy.json'
    out.write_text(json.dumps(compile_policy(),indent=2,ensure_ascii=False)+'\n')
    print(out.name, compile_policy()['sha256'])
