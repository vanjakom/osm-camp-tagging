(ns osm-camp-tagging.repl
  (:require
   [clj-common.as :as as]
   [clj-common.localfs :as fs]
   [clj-common.io :as io]
   [clj-common.json :as json]
   [clj-common.path :as path]
   [clj-geo.import.geojson :as geojson]))

(def data-path ["Users" "vanja" "dataset-local" "osm-camp-tagging"])


;; tags used for first pass filter, element without tags when those removed are
;; ignored, not merged with attribute-set to prevent case when category is not
;; captured
(def ignore-tags
  #{
    "created_by"    
    "check_date"
    "check_date:opening_hours"
    "check_date:crossing"
    "check_date:drinking_water"
    "check_date:internet_access"
    "check_date:lit"
    "check_date:wheelchair"
    
    "source" "source:alt_name"
    "source:addr"
    "source:addr:date"
    "source:capacity"
    "source:construction_date"
    "source:date"
    "source:fee"
    "source:geometry"
    "source:internet_access"
    "source:maxwidth:physical"
    "source:network"
    "source:payment"
    "source:population"

    "start_date"
    "construction_date"

    "layer"
    "image"
    "survey:date"

    ;; todo, some concrete categories added to ignore list
    "highway"

    "bollard"
    "lamp_mount"
    "lamp_type"

    "way" ;; looks like bug, way=0, http://osm.org/way/1213430768 
    })

;; tags that should be unique or semi unique ( address ), not important for
;; categorization
(def uniqueness-tags
  #{
    "addr:housenumber"
    "addr:city"
    "addr:country"
    "addr:postcode"
    "addr:place"
    "addr:street"
    "addr:district"
    "addr:floor"
    "addr:full"
    "addr:province"
    "addr:unit"

    "is_in"
    "is_in:country"
    "is_in:country_code"
    "is_in:county"
    "is_in:municipality"

    "alt_name"
    "facebook"

    ;; probably will need later
    "brand"
    "brand:wikidata"
    "brand:wikipedia"

    "operator:wikidata"
    "operator:wikipedia"

    
    "contact:email"
    "contact:facebook"
    "contact:instagram"
    "contact:mobile"
    "contact:phone"
    "contact:website"
    "contact:fax"
    "contact:skype"
    "contact:twitter"

    "internet_access:ssid"

    "email"
    "fax"
    "name" "name:en" "name:it" "name:pl"
    "name:cs"
    "name:de"
    "name:fr"
    "name:hr"
    "name:pt"
    "name:signed"
    "name:sk"
    "name:uk"

    "ref:gurs:hs_mid"
    "ref:gurs:sta_sid"
    "ref:signed"

    "currency:EUR"
    "currency:HRK"
    
    "note:de"
    "note:en"

    "official_name"
    "old_name"
    "old_name:it"
    
    "mobile"
    "phone"
    "phone2"
    "operator"
    "seamark:name"
    "ref:vatin"
    "url"
    "website"
    "website:menu"
    "wikidata"
    "wikimedia_commons"
    "wikipedia"
    })

;; tags that are not taken into account when category is created
(def category-ignore-tags
  #{
    "operator:type"
    "internet_access:fee"
    "building"
    "building:colour"
    "building:levels"
    "building:levels:underground"
    "building:material"
    "building:part"
    "building:ref"
    "building:use"
    "crossing:markings"
    "fee"
    "ele"
    "ERICard"
    "entrance"
    "camera:angle"
    "camera:direction"
    "camera:mount"
    "camera:type"
    "capacity:cabins"
    "capacity:caravans"
    "capacity:people"
    "capacity:persons"
    "capacity:pitches"
    "capacity:tents"
    "charge"
    "crossing"
    "crossing:island"
    "crossing:signals"
    "crossing_ref"

    "generator:method"
    "generator:output:electricity"
    "generator:output:hot_water"
    "generator:source"
    "generator:type"

    "fire_hydrant:diameter"
    "fire_hydrant:position"
    "fire_hydrant:pressure"
    "fire_hydrant:type"


    "light:count"
    "light:direction"
    "light:lit"
    "light:method"
    "light:mount"


    "communication:antenna"
    "communication:mobile_phone"
    "communication:wlan"


    "roof"
    "roof:colour"
    "roof:levels"
    "roof:material"
    "roof:orientation"
    "roof:shape"

    
    "height"
    "historic"
    "horse"
    "kerb"
    "leaf_type"
    "locked"
    "light"
    "lift_gate:type"
    "motorcar"
    "motor_vehicle"
    "motorcycle"
    "opening_hours"
    "surveillance:type"
    "tactile_paving"
    "toilets:wheelchair"
    "vehicle"
    "ref"
    "wheelchair"
    "bunker_type"

    "description" "note" "fixme"
    "description:de"
    "description:en"

    "maxspeed"
    "beacon" "beacon:colour"
    "seamark" "seamark:type" "seamark:beacon_lateral:category"
    "seamark:beacon_lateral:colour" "seamark:beacon_lateral:colour_pattern"
    "seamark:beacon_lateral:shape" "seamark:beacon_lateral:system"
    "seamark:light:character" "seamark:light:colour"
    "seamark:harbour:category"
    "seamark:light:height"
    "seamark:light:period"
    "seamark:light:range"
    "seamark:light:reference"
    "seamark:light:sequence"
    
    "topmark"
    "wpt_description" "wpt_symbol"})

(def category-ignore
  #{
    "disused:shop=yes"
    
    "natural=cape"
    "man_made=beacon"
    "building=bunker;military=bunker"
    
    ;; ignore traffic for now
    "barrier=bollard"
    "barrier=gate"
    "barrier=lift_gate"
    "traffic_calming=bump"
    "highway=footway"
    "highway=crossing"
    "highway=turning_circle"
    "service=driveway"
    "emergency=fire_extinguisher"})

(def category-map
  {
   "amenity=bar" "кафић"
   "amenity=cafe" "кафић"
   "amenity=car_wash" "перионица за ауте"
   "amenity=fast_food" "брза храна"
   "amenity=ferry_terminal" "трајект"
   "amenity=dive_centre" "ронилачки клуб"
   "amenity=doctors" "хитна помоћ"
   "amenity=doctors;healthcare=doctor" "хитна помоћ"
   "amenity=parking" "паркинг"
   "amenity=reception_desk" "рецепција"
   "amenity=reception_desk;office=camping" "рецепција, други начин"
   "amenity=recycling" "рециклажа"
   "amenity=shower" "тушеви"
   "amenity=telephone" "телефонска говорница"
   "amenity=waste_basket" "канта"
   "amenity=restaurant" "ресторан"
   "amenity=toilets" "тоалети"
   "attraction=water_slide" "водени тобоган"
   "camp_site=reception" "рецепција, други начин"
   "emergency=fire_hydrant" "хидрант"
   "information=office" "канцеларија" ;; treba da se popravi
   "information=office;tourism=information" "центар за туристе"
   "leisure=swimming_pool" "базен"
   "leisure=miniature_golf" "мини голф"
   "leisure=playground" "игралиште"
   "leisure=pitch" "спортски терен"
   "man_made=tower;tourism=viewpoint" "осматрачница"
   "office=camping" "рецепција, други начин"
   "natural=beach" "плажа"
   "playground=slide" "тобоган"
   "shop=bakery" "пекара"
   "shop=convenience" "продавница"
   "shop=greengrocer" "пиљарница"
   "shop=kiosk" "киоск"
   "shop=laundry" "перионица веша"
   "shop=outdoor" "продавница outdoor и камперске опреме"
   "shop=supermarket" "супермаркет"
   "shop=scuba_diving" "продавница ронилачке опреме"
   "tourism=camp_site" "камп"
   "tourism=caravan_site" "камп"
   "tourism=picnic_site" "место за пикник"

   "natural=tree" "дрво"
   "barrier=hedge" "жива ограда"
   "tourism=camp_pitch" "парцела"
   "tourism=chalet" "бунгалов"
   "tourism=apartment" "апартман"
   "landuse=grass" "травната површина"
   "amenity=recycling;recycling_type=container" "контејнер за рециклажу"
   
   ;; special cases, to decide later
   "amenity=dive_centre;shop=scuba_diving" "ронилачки клуб"
   ;; https://wiki.openstreetmap.org/wiki/Tag:amenity%3Dbicycle_rental
   "amenity=bicycle_rental;bicycle_rental=shop;shop=rental" "рентирање бицикала"
   })

(def attributes
  #{
    "female"
    "male"
    "camp_pitch:type"
    "cash_withdrawal:foreign_cards"
    "kids_area"
    "kids_area:indoor"
    "kids_area:outdoor"
    "addr:unit"
    "air_conditioning"
    "bar"
    "access"    
    "bicycle"
    "capacity"
    "caravan"
    "caravans"
    "cuisine"
    "delivery"
    "diet:vegan"
    "diet:beef"
    "diet:chicken"
    "diet:fish"
    "diet:gluten_free"
    "diet:lactose_free"
    "diet:local"
    "diet:meat"
    "diet:mediterranean"
    "diet:noodle"
    "diet:pork"
    "diet:seafood"
    "diet:vegetarian"
    "dish_washing"
    "dog"
    "drinking_water"
    "foot"
    "indoor"
    "indoor_seating"
    "internet_access"
    "internet_access:password"
    "highchair"
    "level"
    "material"
    "nudism"
    "opening_hours"
    "opening_hours:kitchen"
    "outdoor_seating"
    "parking"
    "payment:cash"
    "payment:coins"
    "payment:contactless"
    "payment:credit_cards"
    "payment:debit_cards"
    "payment:telephone_cards"
    "payment:Bmove"
    "payment:cards"
    "payment:credit_card"
    "payment:girocard"
    "payment:mastercard"
    "payment:sms"
    "payment:visa"

    "playground:chain_ladder"
    "playground:playhouse"
    "playground:seesaw"
    "playground:springy"
    "playground:swing"
    "playground:theme"

    "recycling:PET"
    "recycling:aluminium"
    "recycling:batteries"
    "recycling:beverage_cartons"
    "recycling:cans"
    "recycling:cardboard"
    "recycling:cartons"
    "recycling:food_waste"
    "recycling:glass"
    "recycling:glass_bottles"
    "recycling:green_waste"
    "recycling:paper"
    "recycling:paper_packaging"
    "recycling:pet_drink_bottles"
    "recycling:plastic"
    "recycling:plastic_bottles"
    "recycling:plastic_packaging"
    "recycling:scrap_metal"
    "recycling:waste"
    "recycling:wood"


    "permanent_camping"
    "static_caravan:type"
    "power_supply"
    "ref"
    "changing_table"
    "self_service"
    "shower"
    "tents"
    "sanitary_dump_station"
    "sanitary_dump_station:accepted"
    "sanitary_dump_station:chemical_toilet"
    "sanitary_dump_station:grey_water"

    "scuba_diving:education"
    "scuba_diving:air_filling"
    "scuba_diving:air_fill"
    "scuba_diving:rental"
    "seasonal"

    "service:bicycle:pump"
    "service:bicycle:stand"
    "service:bicycle:tools"
    
    
    "socket:cee_blue"
    "socket:schuko"
    "socket:type2"

    "sport"
    "stars"
    "static_caravan"
    "supervised"
    "surveillance"
    "reservation"
    "takeaway"
    "toilets"
    "toilets:disposal"
    "toilets:handwashing"
    "toilets:position"
    "toilets:access"
    "toilets:paper_supplied"
    "unisex"
    "water_point"
})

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
         (not (contains? uniqueness-tags key))
         (not (contains? category-ignore-tags key))
         (not (contains? attributes key))))
      (:tags location))))))

(defn create-search-string [location]
  (clojure.string/join
   ";"
   (map
    (fn [[key value]] (str (.toLowerCase key) "=" (.toLowerCase value)))
    (:tags location))))

(def dataset
  (with-open [is (fs/input-stream (path/child data-path "croatia-camps-poi.geojson"))]
    (filter
     ;; once categorized remove if not something we want to analyse
     (fn [location]
       (let [category-key (create-category-key location)]
         (not (contains? category-ignore category-key))))
     (filter
      ;; ignore locations without tags when ignored tags are removed
      (fn [location]
        (let [tags (into
                    {}
                    (filter
                     (fn [[key value]]
                       (not (contains? ignore-tags key)))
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

 ;; report only unmapped
#_(let [unknown-feature-seq (filter
                           #(nil? (get category-map (create-category-key %)))
                           dataset)]
  (println "sample (" (count unknown-feature-seq) "):")
  (doseq [feature (take 10 unknown-feature-seq)]
    (let []
      (println (:url feature))
      (println (create-category-key feature))
      (doseq [[key value] (:tags feature)]
        (println "\t" key " = " value)))))

 ;; report only unmapped, grouped
(let [unknown-feature-seq (filter
                           #(let [category (create-category-key %)]
                              (and
                               (not-empty category)
                               (nil? (get category-map category))))
                           dataset)
      groupe-by-category (reverse
                          (sort-by
                            #(count (second %))
                            (group-by create-category-key unknown-feature-seq)))]
  (println "sample [" (count groupe-by-category)  "[("(count unknown-feature-seq) "):")
  (doseq [[category feature-seq] (take 50 groupe-by-category)]
    (println "[" (count feature-seq) "]" category)))


;; report only tags
#_(let [unknown-feature-seq (filter
                           #(nil? (get category-map (create-category-key %)))
                           dataset)
      tags-used (->
                 (into
                  #{}
                  (map
                   first
                   (mapcat
                    :tags
                    unknown-feature-seq)))
                 (clojure.set/difference ignore-tags)
                 (clojure.set/difference uniqueness-tags)
                 (clojure.set/difference category-ignore-tags)
                 (clojure.set/difference attributes))]
  (println "sample [" (count tags-used)  "[("(count unknown-feature-seq) "):")
  (doseq [tag (sort tags-used)]
    (println tag)))


;; seljacki grep
#_(let [query "way=0"
        query (.toLowerCase query)
        location-seq (filter
                      #(.contains (create-search-string %) query)
                      dataset)]
    (println "match (" (count location-seq) "):")
    (doseq [feature (take 10 location-seq)]
      (let []
        (println (:url feature))
        (println (create-category-key feature))
        (doseq [[key value] (:tags feature)]
          (println "\t" key " = " value)))))

