package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class NotificationItem implements Serializable {
    @SerializedName("id")
    private int id;
    @SerializedName("user_id")
    private int userId;
    @SerializedName("type")
    private String type; // confirmation, annulation_activite, modification_activite, rappel, etc.
    @SerializedName("message")
    private String message;
    @SerializedName("activite_id")
    private Integer activiteId;
    @SerializedName("lue")
    private boolean lue;
    @SerializedName("created_at")
    private String createdAt;

    public NotificationItem() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Integer getActiviteId() { return activiteId; }
    public void setActiviteId(Integer activiteId) { this.activiteId = activiteId; }

    public boolean isLue() { return lue; }
    public void setLue(boolean lue) { this.lue = lue; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
