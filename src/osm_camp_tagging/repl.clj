(ns osm-camp-tagging.repl
  (:require
   [clj-common.as :as as]
   [clj-common.localfs :as fs]
   [clj-common.io :as io]
   [clj-common.json :as json]
   [clj-common.path :as path]
   [clj-geo.import.geojson :as geojson]))

(def data-path ["Users" "vanja" "dataset-local" "osm-camp-tagging"])

(def ignore-tags
  #{
    "alt_name"
    "source" "source:alt_name"
    "name" "name:it" "name:pl"
    "wikidata"})

(def attribute-tags
  #{})

(def ignore-categories
  #{
    "natural=cape"})

(defn create-category-key [location]
  ;; takes location, removes ignore-tags, attribute-tags

  ;; sort remaining and create string

  (clojure.string/join
   ";"
   (map
    #(str (first %) "=" (second %))
    (sort-by
     first
     (filter
      (fn [[key value]]
        (and
         (not (contains? ignore-tags key))
         (not (contains? attribute-tags key))))
      (:tags location))))))


(def dataset
  (with-open [is (fs/input-stream (path/child data-path "croatia-camps-poi.geojson"))]
    (filter
     (fn [location]
       (let [category-key (create-category-key location)]
         (not (contains? ignore-categories category-key))))
     (filter
      ;; ignore locations without tags when ignored tags are removed
      (fn [location]
        (let [tags (into
                    {}
                    (filter
                     (fn [[key value]]
                       (contains? ignore-tags key))
                     (:tags location)))]
          (> (count tags) 0)))
      (map
       (fn [feature]
         ;; convert to osm like format
         (let [id (get-in feature ["properties" "@id"])
               type (get-in feature ["properties" "@type"])]
           {
            :longitude (get-in feature ["geometry" "coordinates" 1])
            :latitude (get-in feature ["geometry" "coordinates" 0])
            :type (keyword type)
            :id (as/as-long id)
            ;; added for easier access
            :url (str "http://osm.org/" type "/" id)
            :tags (dissoc
                   (get feature "properties")
                   "@id" "@type")}))
       (get (json/read is) "features"))))))

(do
  (println "sample:")
  (doseq [feature (take 100 dataset)]
    (let []
      (println (:url feature))
      (println (create-category-key feature))
      (doseq [[key value] (:tags feature)]
        (println "\t" key " = " value)))))


