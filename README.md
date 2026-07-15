
Idea:  

Understand what tags are used to tag objects inside campsite.  

Majority of code is created with Claude.  

Log:  

20260714  
```
osmium \
   tags-filter \
   /Users/vanja/dataset-local/geofabrik/croatia-260713.osm.pbf \
   wr/tourism=camp_site \
   -o /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps.pbf \
   --overwrite
   
osmium \
   export \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps.pbf \
   -o /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps.geojson \
   --overwrite

python3 \
   merge_polys.py \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps.geojson \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-merged.geojson

osmium \
   extract \
   --polygon \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-merged.geojson \
   -s smart \
   /Users/vanja/dataset-local/geofabrik/croatia-260713.osm.pbf \
   -o \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-full.pbf \
   --overwrite
   
osmium \
   tags-filter \
   -i \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-full.pbf \
   w/highway \
   -o \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-poi.pbf \
   --overwrite
   
osmium \
   export \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-poi.pbf \
   -a type,id \
   -o \
   /Users/vanja/dataset-local/osm-camp-tagging/croatia-camps-poi.geojson \
   --overwrite




```



```
brew install osmium-tool
```
