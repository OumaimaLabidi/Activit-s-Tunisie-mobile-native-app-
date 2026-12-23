package com.example.activitestunisie.data.repository;

public interface ResultCallback<T> {
    void onSuccess(T data);
    void onError(String errorMessage);
}
