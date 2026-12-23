package com.example.activitestunisie.data.api;

import android.content.Context;
import com.example.activitestunisie.BuildConfig;
import com.example.activitestunisie.util.GsonProvider;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static ApiService apiService;
    private static PersistentCookieJar cookieJar;

    public static synchronized ApiService getApiService(Context context) {
        if (apiService == null) {
            cookieJar = new PersistentCookieJar(context);

            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);

            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .cookieJar(cookieJar)
                    .addInterceptor(logging)
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .writeTimeout(5, TimeUnit.SECONDS)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(GsonProvider.getGson()))
                    .build();

            apiService = retrofit.create(ApiService.class);
        }
        return apiService;
    }

    public static PersistentCookieJar getCookieJar() {
        return cookieJar;
    }
}
