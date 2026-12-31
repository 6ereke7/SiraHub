package com.sirahub.service;

import static com.sirahub.model.Role.ADMIN;
import static com.sirahub.model.Role.EMPLOYER;
import static com.sirahub.model.Role.HR_MANAGER;
import static com.sirahub.model.Role.JOB_SEEKER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sirahub.service.RoleChangePolicy.Result;
import org.junit.jupiter.api.Test;

/** Which role changes an Admin may make (FR-40). */
class RoleChangePolicyTest {

    @Test
    void employerAndHrManagerOfACompanyCanSwap() {
        assertEquals(Result.OK, RoleChangePolicy.check(HR_MANAGER, HR_MANAGER, EMPLOYER, 3, false, 0));
        assertEquals(Result.OK, RoleChangePolicy.check(EMPLOYER, EMPLOYER, HR_MANAGER, 3, false, 1));
    }

    @Test
    void theLastEmployerStays() {
        assertEquals(Result.LAST_EMPLOYER, RoleChangePolicy.check(EMPLOYER, EMPLOYER, HR_MANAGER, 3, false, 0));
    }

    @Test
    void otherRolesCannotChange() {
        assertEquals(Result.NOT_ALLOWED, RoleChangePolicy.check(JOB_SEEKER, JOB_SEEKER, EMPLOYER, 0, false, 0));
        assertEquals(Result.NOT_ALLOWED, RoleChangePolicy.check(EMPLOYER, EMPLOYER, JOB_SEEKER, 3, false, 2));
        assertEquals(Result.NOT_ALLOWED, RoleChangePolicy.check(EMPLOYER, EMPLOYER, ADMIN, 3, false, 2));
        assertEquals(Result.NOT_ALLOWED, RoleChangePolicy.check(ADMIN, ADMIN, EMPLOYER, 0, false, 0));
    }

    @Test
    void refusalsForCompanyAccounts() {
        assertEquals(Result.NO_COMPANY, RoleChangePolicy.check(EMPLOYER, EMPLOYER, HR_MANAGER, 0, false, 5));
        assertEquals(Result.INVITED, RoleChangePolicy.check(HR_MANAGER, HR_MANAGER, EMPLOYER, 3, true, 0));
    }

    @Test
    void staleOrRepeatedRequestsChangeNothing() {
        assertEquals(Result.CHANGED_MEANWHILE, RoleChangePolicy.check(HR_MANAGER, EMPLOYER, EMPLOYER, 3, false, 0));
        assertEquals(Result.SAME, RoleChangePolicy.check(EMPLOYER, EMPLOYER, EMPLOYER, 3, false, 0));
        assertEquals(Result.MISSING, RoleChangePolicy.check(EMPLOYER, null, HR_MANAGER, 3, false, 0));
    }

    @Test
    void theOtherRoleShownToTheAdmin() {
        assertEquals(HR_MANAGER, RoleChangePolicy.otherRole(EMPLOYER));
        assertEquals(EMPLOYER, RoleChangePolicy.otherRole(HR_MANAGER));
        assertNull(RoleChangePolicy.otherRole(JOB_SEEKER));
        assertNull(RoleChangePolicy.otherRole(ADMIN));
    }
}
