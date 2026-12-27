"""Adds the proof forms to a copy of the demo. Usage: overlay.py <dir>. Fails if the demo no longer looks as expected."""
import shutil, sys, os
d = sys.argv[1]; here = os.path.dirname(os.path.abspath(__file__))
shutil.copytree(os.path.join(here, 'overlay'), d, dirs_exist_ok=True)
p = os.path.join(d, 'src/demo/com/example/ui/ui.cljc'); s = open(p).read()
def add(after, text):
    global s
    assert s.count(after) == 1, after
    s = s.replace(after, after + text)
add('   [com.example.ui.invoice-report :refer [InvoiceReport]]\n', '   [com.example.ui.proof-forms :refer [MessageForm TidyForm]]\n')
add('        (scr/rstate {:route/target `LandingPage})\n', '''        (form/form-route-state {:route/target TidyForm :route/params #{:id}})
        (form/form-route-state {:route/target MessageForm :route/params #{:id}})
''')
add('''(fn [] (scr/route-to! this AccountInvoices {:account/id (new-uuid 101)})))\n''', '''          (nav-button "Customer" (fn [] (form/edit! this TidyForm (new-uuid 901))))
          (nav-button "Customer (message only)" (fn [] (form/edit! this MessageForm (new-uuid 901))))
''')
open(p, 'w').write(s)
