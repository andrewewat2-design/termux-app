package com.termux.app.ai;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Fail-closed policy baseline for AI Workspace operations.
 *
 * This class does not execute commands or access files. It only returns a decision
 * for a future request handler. The transport is not implemented in this milestone.
 */
public final class AiWorkspacePolicy {

    public enum Operation {
        STATUS,
        CAPABILITIES,
        LIST_WORKSPACE,
        READ_FILE,
        WRITE_FILE,
        APPLY_PATCH,
        RUN_COMMAND,
        INSTALL_PACKAGE,
        DELETE,
        GIT_COMMIT,
        GIT_PUSH,
        NETWORK_ACCESS,
        PRIVILEGE_CHANGE
    }

    public enum Decision {
        ALLOW,
        REQUIRE_APPROVAL,
        DENY
    }

    private final Set<String> readableWorkspaceIds;
    private final boolean remoteReadEnabled;

    public AiWorkspacePolicy(Set<String> readableWorkspaceIds, boolean remoteReadEnabled) {
        if (readableWorkspaceIds == null) {
            this.readableWorkspaceIds = Collections.emptySet();
        } else {
            this.readableWorkspaceIds = Collections.unmodifiableSet(new HashSet<>(readableWorkspaceIds));
        }
        this.remoteReadEnabled = remoteReadEnabled;
    }

    /**
     * Evaluate an operation. Privileged operations are never authorized by this
     * baseline, even if a caller claims that approval was obtained elsewhere.
     * A future approval subsystem must use a scoped, one-time approval record.
     */
    public Decision evaluate(Operation operation, String workspaceId) {
        if (operation == null) return Decision.DENY;

        switch (operation) {
            case STATUS:
            case CAPABILITIES:
                return Decision.ALLOW;
            case LIST_WORKSPACE:
            case READ_FILE:
                if (remoteReadEnabled && workspaceId != null
                    && readableWorkspaceIds.contains(workspaceId)) {
                    return Decision.ALLOW;
                }
                return Decision.DENY;
            case WRITE_FILE:
            case APPLY_PATCH:
                return Decision.REQUIRE_APPROVAL;
            case RUN_COMMAND:
            case INSTALL_PACKAGE:
            case DELETE:
            case GIT_COMMIT:
            case GIT_PUSH:
            case NETWORK_ACCESS:
            case PRIVILEGE_CHANGE:
            default:
                return Decision.DENY;
        }
    }
}
