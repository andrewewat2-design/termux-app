package com.termux.app.ai;

import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class AiWorkspacePolicyTest {

    @Test
    public void statusAndCapabilitiesAreReadOnlyAllowed() {
        AiWorkspacePolicy policy = new AiWorkspacePolicy(Collections.emptySet(), false);
        Assert.assertEquals(AiWorkspacePolicy.Decision.ALLOW,
            policy.evaluate(AiWorkspacePolicy.Operation.STATUS, null));
        Assert.assertEquals(AiWorkspacePolicy.Decision.ALLOW,
            policy.evaluate(AiWorkspacePolicy.Operation.CAPABILITIES, null));
    }

    @Test
    public void workspaceReadsRequireExplicitAllowlistAndReadToggle() {
        Set<String> allowed = new HashSet<>();
        allowed.add("project-a");

        AiWorkspacePolicy enabled = new AiWorkspacePolicy(allowed, true);
        Assert.assertEquals(AiWorkspacePolicy.Decision.ALLOW,
            enabled.evaluate(AiWorkspacePolicy.Operation.LIST_WORKSPACE, "project-a"));
        Assert.assertEquals(AiWorkspacePolicy.Decision.ALLOW,
            enabled.evaluate(AiWorkspacePolicy.Operation.READ_FILE, "project-a"));
        Assert.assertEquals(AiWorkspacePolicy.Decision.DENY,
            enabled.evaluate(AiWorkspacePolicy.Operation.READ_FILE, "project-b"));

        AiWorkspacePolicy disabled = new AiWorkspacePolicy(allowed, false);
        Assert.assertEquals(AiWorkspacePolicy.Decision.DENY,
            disabled.evaluate(AiWorkspacePolicy.Operation.READ_FILE, "project-a"));
    }

    @Test
    public void writesAndPatchesRequireApproval() {
        AiWorkspacePolicy policy = new AiWorkspacePolicy(Collections.emptySet(), false);
        Assert.assertEquals(AiWorkspacePolicy.Decision.REQUIRE_APPROVAL,
            policy.evaluate(AiWorkspacePolicy.Operation.WRITE_FILE, "project-a"));
        Assert.assertEquals(AiWorkspacePolicy.Decision.REQUIRE_APPROVAL,
            policy.evaluate(AiWorkspacePolicy.Operation.APPLY_PATCH, "project-a"));
    }

    @Test
    public void highRiskOperationsAreDeniedByDefault() {
        AiWorkspacePolicy policy = new AiWorkspacePolicy(Collections.emptySet(), false);
        AiWorkspacePolicy.Operation[] blocked = {
            AiWorkspacePolicy.Operation.RUN_COMMAND,
            AiWorkspacePolicy.Operation.INSTALL_PACKAGE,
            AiWorkspacePolicy.Operation.DELETE,
            AiWorkspacePolicy.Operation.GIT_COMMIT,
            AiWorkspacePolicy.Operation.GIT_PUSH,
            AiWorkspacePolicy.Operation.NETWORK_ACCESS,
            AiWorkspacePolicy.Operation.PRIVILEGE_CHANGE
        };

        for (AiWorkspacePolicy.Operation operation : blocked) {
            Assert.assertEquals(operation.name(), AiWorkspacePolicy.Decision.DENY,
                policy.evaluate(operation, "project-a"));
        }
    }

    @Test
    public void nullOperationIsDenied() {
        AiWorkspacePolicy policy = new AiWorkspacePolicy(Collections.emptySet(), false);
        Assert.assertEquals(AiWorkspacePolicy.Decision.DENY, policy.evaluate(null, null));
    }
}
