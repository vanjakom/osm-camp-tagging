[notemd]
[tag:osm]
[tag:camp]
[tag:kamp]
[tag:osmcamptagging]
[tag:tagging]

# #homepage Закључци после читања документације, истраживања мапираних кампова
notemd компатибилан документ

# #recepcija рецепција

Постоје три начина да се означи рецепција, универзални:
```
amenity=reception_desk
```
специфични за камповање:
```
camp_site=reception
```
и трећи:
```
office = camping
```
camp_site се још користи и за базичну класификацију кампа. Други начин је доста
коришћен али не може да се упореди са првим пошто је први генерални таг. Други 
има проблем што се користи и у друге намене и као подтаг за tourism=camp_site. 
Трећи се баш доста користи ал опет има специфичност што је само за кампове а 
уноси проблем код већих кампова где су канцеларије одвојене од рецепције. 
Одлучио се да користим amenity=reception_desk али би у trek-mate требало 
подржати све.


# #reference

[1] https://wiki.openstreetmap.org/wiki/Tag:tourism%3Dcamp_site
[2] https://wiki.openstreetmap.org/wiki/Proposal:Extend_camp_site
[3] https://wiki.openstreetmap.org/wiki/Proposal_talk:Extend_camp_site
[4] https://wiki.openstreetmap.org/wiki/Key%3Acamp_site
[5] https://wiki.openstreetmap.org/wiki/Tag%3Aoffice%3Dcamping
