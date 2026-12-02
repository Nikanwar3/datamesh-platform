package com.datamesh.quality.engine;

import com.datamesh.quality.domain.QualityCheckStatus;

public record QualityCheckOutcome(
        QualityCheckStatus status,
        long recordsChecked,
        long recordsFailed,
        String message
) {
    public static QualityCheckOutcome passed(long recordsChecked, String message) {
        return new QualityCheckOutcome(QualityCheckStatus.PASSED, recordsChecked, 0, message);
    }

    public static QualityCheckOutcome failed(long recordsChecked, long recordsFailed, String message) {
        return new QualityCheckOutcome(QualityCheckStatus.FAILED, recordsChecked, recordsFailed, message);
    }
}
