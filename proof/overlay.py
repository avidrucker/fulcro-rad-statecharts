"""Adds the proof forms to a copy of the demo. Usage: overlay.py <dir>. Fails if the demo no longer looks as expected."""
import shutil, sys, os
d = sys.argv[1]; here = os.path.dirname(os.path.abspath(__file__))
shutil.copytree(os.path.join(here, 'overlay'), d, dirs_exist_ok=True)
p = os.path.join(d, 'src/demo/com/example/ui/ui.cljc'); s = open(p).read()
def add(after, text):
    global s
    assert s.count(after) == 1, after
    s = s.replace(after, after + text)
add('   [com.example.ui.invoice-report :refer [InvoiceReport]]\n', '   [com.example.ui.proof-forms :refer [CustomerForm] :as proof]\n')
add('        (scr/rstate {:route/target `LandingPage})\n', '''        (form/form-route-state {:route/target CustomerForm :route/params #{:id}})
''')
add('''(fn [] (scr/route-to! this AccountInvoices {:account/id (new-uuid 101)})))\n''', '''          (dom/select {:data-story "after-save" :defaultValue "show a message"
                       :onChange   (fn [e] (reset! proof/chosen (evt/target-value e)))}
            (mapv (fn [k] (dom/option {:key k :value k} k)) (sort (keys proof/after-save))))
          (nav-button "Customer" (fn [] (form/edit! this CustomerForm (new-uuid 901))))
''')
add('   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]\n', '   [com.fulcrologic.fulcro.dom.events :as evt]\n')
add('[CustomerForm] :as proof]\n', '   [com.example.ui.proof-reports :as proof-reports :refer [ReportPage]]\n')
add('        (scr/rstate {:route/target `LandingPage})\n', '        (scr/rstate {:route/target `ReportPage})\n')
add('''(form/edit! this CustomerForm (new-uuid 901))))\n''', '''          (dom/select {:data-story "screen" :defaultValue "list"
                       :onChange   (fn [e] (swap! proof-reports/chosen assoc :screen (evt/target-value e)))}
            (mapv (fn [k] (dom/option {:key k :value k} k)) (sort (keys proof-reports/screens))))
          (dom/input {:data-story "link" :placeholder "status in the link" :size 14 :defaultValue ""
                      :onChange   (fn [e] (swap! proof-reports/chosen assoc :link (evt/target-value e)))})
          (nav-button "Open" (fn [] (proof-reports/open! this (:screen @proof-reports/chosen) (:link @proof-reports/chosen))))
''')
# The two-lights prototype (issue 50) opens the customer that the database reader looks at.
s = s.replace('LightsForm (new-uuid 100)', 'LightsForm (new-uuid 901)')
open(p, 'w').write(s)
p = os.path.join(d, 'src/demo/com/example/model.cljc'); s = open(p).read()
add('   [com.example.model.line-item :as line-item]\n', '   [com.example.model.proof :as proof]\n')
add('                           line-item/attributes', '\n                           proof/attributes')
open(p, 'w').write(s)
