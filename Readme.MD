This application is a demo of a location-based recommendation service that relies on the Google API to categorize and recommend local services.   
Initially, data primarily comes from the Google API;   
Later, other APIs can be called to collect and integrate local service data, creating a comprehensive local service app.  

Technology Stack:
Java/Room Database/Retrofit/Firebase Auth/Google Maps API  

1.Welcome screen:：    
![img.png](img.png)  
2.Login screen：    
![img_1.png](img_1.png)  
3.Permission prompts after login：        
![img_2.png](img_2.png)    
4. The first option (main page)：    
![img_3.png](img_3.png)  
5. Click the MEDIC tab：  
![img_4.png](img_4.png)
6. Select a record in the list and click：  
![img_5.png](img_5.png)
7. Select the second option and search (map page)： 
![img_6.png](img_6.png)
8. Select the search record and click to enter the details page.：  
![img_7.png](img_7.png)
9. The third option (help interface)：  
![img_8.png](img_8.png)
10. The fourth option (settings interface)：  
![img_9.png](img_9.png)


Change three places to use:  
1.Generate google-service.json from Google cloud console  
2.Add google_maps_key in the strings.xml 
3.Add google_maps_key for PLACES_API_KEY in the Constants.java file  




