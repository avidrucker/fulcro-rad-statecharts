(ns com.example.model.part
  "Added for issue 16, not part of Tony's demo: parts whose id is a part number, such as 1-23."
  (:require
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]))

(defattr part-number :part/number :string
  {ao/identity? true
   ao/schema    :production})

(defattr part-name :part/name :string
  {ao/identities #{:part/number}
   ao/schema     :production})

(def attributes [part-number part-name])
