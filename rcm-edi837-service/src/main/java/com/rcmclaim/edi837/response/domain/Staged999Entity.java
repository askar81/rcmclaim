package com.rcmclaim.edi837.response.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One AK2/AK5 acknowledged transaction set within a 999 functional acknowledgment. */
@Entity
@Table(name = "staged_999", schema = "staging")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Staged999Entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "response_file_id", nullable = false)
    private Long responseFileId;

    @Column(name = "functional_group_control_number", length = 9)
    private String functionalGroupControlNumber;

    @Column(name = "transaction_set_identifier_code", length = 10)
    private String transactionSetIdentifierCode;

    @Column(name = "transaction_set_control_number", length = 9)
    private String transactionSetControlNumber;

    /** AK501: A=Accepted, E=Accepted with errors, M/R/W/X=various rejections. */
    @Column(name = "transaction_set_ack_code", length = 1)
    private String transactionSetAckCode;

    /** AK901 from the AK9 trailer: overall functional group status, same for every row from one file. */
    @Column(name = "group_ack_code", length = 1)
    private String groupAckCode;

    @Column(name = "syntax_error_codes")
    private String syntaxErrorCodes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Staged999Entity(Long responseFileId, String functionalGroupControlNumber,
                            String transactionSetIdentifierCode, String transactionSetControlNumber,
                            String transactionSetAckCode, String groupAckCode, String syntaxErrorCodes) {
        this.responseFileId = responseFileId;
        this.functionalGroupControlNumber = functionalGroupControlNumber;
        this.transactionSetIdentifierCode = transactionSetIdentifierCode;
        this.transactionSetControlNumber = transactionSetControlNumber;
        this.transactionSetAckCode = transactionSetAckCode;
        this.groupAckCode = groupAckCode;
        this.syntaxErrorCodes = syntaxErrorCodes;
        this.createdAt = Instant.now();
    }
}
