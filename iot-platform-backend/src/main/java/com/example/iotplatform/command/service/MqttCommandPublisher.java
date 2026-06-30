package com.example.iotplatform.command.service;

public interface MqttCommandPublisher {

    void publish(String topic, String payload);
}
