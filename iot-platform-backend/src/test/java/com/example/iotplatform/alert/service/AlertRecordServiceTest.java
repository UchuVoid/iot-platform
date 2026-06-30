package com.example.iotplatform.alert.service;

import com.example.iotplatform.alert.dto.AlertConfirmRequest;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertRecordServiceTest {

    @Mock
    private AlertRecordMapper alertRecordMapper;

    @InjectMocks
    private AlertRecordService alertRecordService;

    @Test
    void confirmRecordChangesStatusToConfirmed() {
        AlertRecord record = new AlertRecord();
        record.setId(1L);
        record.setDeviceId("DVC_TEMP_001");
        record.setProductId("P_TEMP_SENSOR");
        record.setStatus("pending");
        record.setAlertTime(LocalDateTime.now());

        when(alertRecordMapper.selectById(1L)).thenReturn(record);
        when(alertRecordMapper.updateById(any(AlertRecord.class))).thenReturn(1);

        AlertConfirmRequest request = new AlertConfirmRequest();
        request.setRemark("已处理");

        var response = alertRecordService.confirmRecord(1L, request);

        assertThat(response.getStatus()).isEqualTo("confirmed");
        assertThat(response.getRemark()).isEqualTo("已处理");
        verify(alertRecordMapper).updateById(any(AlertRecord.class));
    }

    @Test
    void confirmRecordThrowsWhenMissing() {
        when(alertRecordMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> alertRecordService.confirmRecord(99L, new AlertConfirmRequest()))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("alert record not found");
                });
    }
}
