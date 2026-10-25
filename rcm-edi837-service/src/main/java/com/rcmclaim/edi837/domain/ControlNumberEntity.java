package com.rcmclaim.edi837.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "control_numbers", schema = "edi")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ControlNumberEntity {

    /** {@code <clearinghouse>|<counterType>}, e.g. "CH1|ISA". */
    @Id
    @Column(name = "id", length = 80)
    private String id;

    @Column(name = "clearinghouse", nullable = false, length = 50)
    private String clearinghouse;

    @Column(name = "counter_type", nullable = false, length = 10)
    private String counterType;

    @Column(name = "current_value", nullable = false)
    private long currentValue;

    public ControlNumberEntity(String id, String clearinghouse, String counterType, long currentValue) {
        this.id = id;
        this.clearinghouse = clearinghouse;
        this.counterType = counterType;
        this.currentValue = currentValue;
    }
}
