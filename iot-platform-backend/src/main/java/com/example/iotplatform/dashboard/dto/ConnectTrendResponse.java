package com.example.iotplatform.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConnectTrendResponse {

    private String date;

    private long onlineCount;

    private long offlineCount;
}
