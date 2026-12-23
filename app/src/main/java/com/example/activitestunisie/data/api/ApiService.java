package com.example.activitestunisie.data.api;

import com.google.gson.JsonObject;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {
    @POST("api.php")
    Call<JsonObject> postAction(@Body Map<String, Object> body);
}
