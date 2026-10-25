package com.rcmclaim.edi837.service;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClaimGroupingServiceTest {

    private final ClaimGroupingService service = new ClaimGroupingService();

    @Test
    void groupsByClaimTypeAndClearinghouse() {
        EdiClaimEntity p1 = claim("P1", ClaimType.PROFESSIONAL, "CH1");
        EdiClaimEntity p2 = claim("P2", ClaimType.PROFESSIONAL, "CH1");
        EdiClaimEntity i1 = claim("I1", ClaimType.INSTITUTIONAL, "CH1");
        EdiClaimEntity p3 = claim("P3", ClaimType.PROFESSIONAL, "CH2");

        List<ClaimGroup> groups = service.group(List.of(p1, p2, i1, p3));

        assertThat(groups).hasSize(3);
        assertThat(groups).anySatisfy(g -> {
            assertThat(g.claimType()).isEqualTo(ClaimType.PROFESSIONAL);
            assertThat(g.clearinghouse()).isEqualTo("CH1");
            assertThat(g.claims()).containsExactly(p1, p2);
        });
        assertThat(groups).anySatisfy(g -> {
            assertThat(g.claimType()).isEqualTo(ClaimType.INSTITUTIONAL);
            assertThat(g.clearinghouse()).isEqualTo("CH1");
            assertThat(g.claims()).containsExactly(i1);
        });
        assertThat(groups).anySatisfy(g -> {
            assertThat(g.claimType()).isEqualTo(ClaimType.PROFESSIONAL);
            assertThat(g.clearinghouse()).isEqualTo("CH2");
            assertThat(g.claims()).containsExactly(p3);
        });
    }

    @Test
    void emptyInputProducesNoGroups() {
        assertThat(service.group(List.of())).isEmpty();
    }

    private EdiClaimEntity claim(String id, ClaimType type, String clearinghouse) {
        return new EdiClaimEntity(id, 1, type, clearinghouse, ClaimStatus.READY_FOR_837, "{}");
    }
}
