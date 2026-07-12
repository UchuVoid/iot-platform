package com.example.iotplatform.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceCreateRequest;
import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.dto.DeviceResponse;
import com.example.iotplatform.device.dto.DeviceUpdateRequest;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.entity.DeviceShadow;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.mapper.DeviceShadowMapper;
import com.example.iotplatform.device.support.DeviceShadowDefaults;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.product.mapper.ProductMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceShadowMapper deviceShadowMapper;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private DeviceService deviceService;

    @Test
    void createDeviceThrowsNotFoundWhenProductMissing() {
        DeviceCreateRequest request = buildCreateRequest();

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(null);

        assertThatThrownBy(() -> deviceService.createDevice(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("product not found");
                });
    }

    @Test
    void createDeviceThrowsConflictWhenNodeIdDuplicate() {
        DeviceCreateRequest request = buildCreateRequest();

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(buildProduct());
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> deviceService.createDevice(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                    assertThat(businessException.getMessage()).isEqualTo("nodeId already exists");
                });
    }

    @Test
    void createDeviceGeneratesDeviceIdSecretAndShadow() {
        DeviceCreateRequest request = buildCreateRequest();
        Product product = buildProduct();

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(product);
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(deviceMapper.insert(any(Device.class))).thenReturn(1);
        when(deviceShadowMapper.insert(any(DeviceShadow.class))).thenReturn(1);

        DeviceDetailResponse response = deviceService.createDevice(request);

        ArgumentCaptor<Device> deviceCaptor = ArgumentCaptor.forClass(Device.class);
        verify(deviceMapper).insert(deviceCaptor.capture());

        ArgumentCaptor<DeviceShadow> shadowCaptor = ArgumentCaptor.forClass(DeviceShadow.class);
        verify(deviceShadowMapper).insert(shadowCaptor.capture());

        Device savedDevice = deviceCaptor.getValue();
        assertThat(savedDevice.getDeviceId()).startsWith("DVC_");
        assertThat(savedDevice.getSecret()).hasSize(32);
        assertThat(savedDevice.getStatus()).isEqualTo("offline");
        assertThat(savedDevice.getLocation()).isEqualTo("教学楼A区");
        assertThat(response.getDeviceId()).startsWith("DVC_");
        assertThat(response.getSecret()).isNotBlank();
        assertThat(response.getStatus()).isEqualTo("offline");
        assertThat(response.getProductName()).isEqualTo("温湿度传感器");
        assertThat(response.getProductType()).isEqualTo("sensor");
        assertThat(response.getLocation()).isEqualTo("教学楼A区");

        DeviceShadow savedShadow = shadowCaptor.getValue();
        assertThat(savedShadow.getDeviceId()).isEqualTo(savedDevice.getDeviceId());
        assertThat(savedShadow.getShadowData()).isEqualTo(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        assertThat(savedShadow.getVersion()).isEqualTo(DeviceShadowDefaults.INITIAL_VERSION);
    }

    @Test
    void getDeviceThrowsNotFoundWhenMissing() {
        when(deviceMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> deviceService.getDevice("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("device not found");
                });
    }

    @Test
    void updateDeviceUpdatesDeviceNameAndLocation() {
        Device device = buildDevice("DVC_TEST001");
        device.setDeviceName("旧名称");
        device.setLocation("旧机房");

        DeviceUpdateRequest request = new DeviceUpdateRequest();
        request.setDeviceName("新名称");
        request.setLocation("实验室B区");

        when(deviceMapper.selectById("DVC_TEST001")).thenReturn(device);
        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(buildProduct());
        when(deviceMapper.updateById(any(Device.class))).thenReturn(1);

        DeviceDetailResponse response = deviceService.updateDevice("DVC_TEST001", request);

        assertThat(response.getDeviceName()).isEqualTo("新名称");
        assertThat(response.getLocation()).isEqualTo("实验室B区");
        assertThat(response.getProductName()).isEqualTo("温湿度传感器");
        assertThat(device.getDeviceName()).isEqualTo("新名称");
        assertThat(device.getLocation()).isEqualTo("实验室B区");
    }

    @Test
    void deleteDeviceThrowsNotFoundWhenMissing() {
        when(deviceMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> deviceService.deleteDevice("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                });
    }

    @Test
    void deleteDeviceDeletesShadowExplicitly() {
        when(deviceMapper.selectById("DVC_TEST001")).thenReturn(buildDevice("DVC_TEST001"));
        when(deviceShadowMapper.deleteById("DVC_TEST001")).thenReturn(1);
        when(deviceMapper.deleteById("DVC_TEST001")).thenReturn(1);

        deviceService.deleteDevice("DVC_TEST001");

        verify(deviceShadowMapper).deleteById("DVC_TEST001");
        verify(deviceMapper).deleteById("DVC_TEST001");
    }

    @Test
    void listDevicesFiltersByProductId() {
        Device device = buildDevice("DVC_TEST001");

        when(deviceMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(device));
        when(productMapper.selectBatchIds(List.of("P_TEMP_SENSOR"))).thenReturn(List.of(buildProduct()));

        List<DeviceResponse> responses = deviceService.listDevices("P_TEMP_SENSOR");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getProductName()).isEqualTo("温湿度传感器");
        assertThat(responses.get(0).getProductType()).isEqualTo("sensor");
        assertThat(responses.get(0).getLocation()).isEqualTo("教学楼A区");
    }

    private DeviceCreateRequest buildCreateRequest() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        request.setProductId("P_TEMP_SENSOR");
        request.setNodeId("TEMP-MOCK-002");
        request.setDeviceName("测试温湿度设备02");
        request.setLocation(" 教学楼A区 ");
        return request;
    }

    private Product buildProduct() {
        Product product = new Product();
        product.setId("P_TEMP_SENSOR");
        product.setName("温湿度传感器");
        product.setType("sensor");
        return product;
    }

    private Device buildDevice(String deviceId) {
        Device device = new Device();
        device.setDeviceId(deviceId);
        device.setProductId("P_TEMP_SENSOR");
        device.setNodeId("TEMP-MOCK-001");
        device.setDeviceName("测试设备");
        device.setLocation("教学楼A区");
        device.setSecret("abc123");
        device.setStatus("offline");
        device.setCreatedTime(LocalDateTime.now());
        device.setUpdatedTime(LocalDateTime.now());
        return device;
    }
}
