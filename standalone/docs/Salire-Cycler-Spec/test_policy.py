import unittest
from compile_policy import compile_policy, catalogue
class PolicyTests(unittest.TestCase):
    def test_catalogue(self):
        c=catalogue()
        self.assertEqual([v['fixed_count'] for v in c.values()],[1,2,6,19,63])
        self.assertEqual([v['free_count'] for v in c.values()],[1,1,2,5,12])
        for n,v in c.items():
            shapes=[tuple(s) for f in v['families'] for s in f['orientations']]
            self.assertEqual(len(shapes),len(set(shapes)))
            for s in shapes:
                self.assertEqual(len(s),int(n))
                reached={s[0]}
                while True:
                    nxt=reached|{(x,y) for x,y in s if any(abs(x-a)+abs(y-b)==1 for a,b in reached)}
                    if nxt==reached: break
                    reached=nxt
                self.assertEqual(len(reached),len(s))
    def test_determinism(self):
        self.assertEqual(compile_policy(),compile_policy())
    def test_storage(self):
        m=compile_policy()['modules']
        self.assertFalse(m['09_feedback']['persistent'])
        self.assertFalse(m['11_storage']['persist_seed'])
        self.assertEqual(m['05_uniqueness']['accept'],['UNIQUE'])
if __name__=='__main__': unittest.main()
