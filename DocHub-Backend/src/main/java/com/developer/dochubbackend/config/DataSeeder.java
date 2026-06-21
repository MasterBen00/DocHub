package com.developer.dochubbackend.config;

import com.developer.dochubbackend.document.infrastructure.DocumentEntity;
import com.developer.dochubbackend.document.infrastructure.DocumentRepository;
import com.developer.dochubbackend.document.infrastructure.FolderEntity;
import com.developer.dochubbackend.document.infrastructure.FolderRepository;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import com.developer.dochubbackend.workspace.domain.WorkspaceRole;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceEntity;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberEntity;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberId;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberRepository;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds a demo workspace on first boot so a fresh deployment is immediately
 * usable. Enabled with {@code COLLABDOC_SEED_ENABLED=true}. Idempotent: it does
 * nothing once the demo user exists.
 */
@Component
@ConditionalOnProperty(name = "collabdoc.seed.enabled", havingValue = "true")
class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEMO_EMAIL = "demo@dochub.local";

    private final UserRepository users;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final FolderRepository folders;
    private final DocumentRepository documents;

    DataSeeder(UserRepository users, WorkspaceRepository workspaces, WorkspaceMemberRepository members,
               FolderRepository folders, DocumentRepository documents) {
        this.users = users;
        this.workspaces = workspaces;
        this.members = members;
        this.folders = folders;
        this.documents = documents;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.findByEmailIgnoreCase(DEMO_EMAIL).isPresent()) {
            return;
        }
        log.info("Seeding demo workspace for {}", DEMO_EMAIL);

        UserEntity demo = new UserEntity();
        demo.setEmail(DEMO_EMAIL);
        demo.setDisplayName("Demo User");
        users.save(demo);

        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName("Acme Product Team");
        workspace.setOwner(demo);
        workspace.setSlug("acme-product-team");
        workspaces.save(workspace);

        WorkspaceMemberEntity ownerMember = new WorkspaceMemberEntity();
        ownerMember.setWorkspace(workspace);
        ownerMember.setUser(demo);
        ownerMember.setId(new WorkspaceMemberId(workspace.getId(), demo.getId()));
        ownerMember.setRole(WorkspaceRole.OWNER);
        members.save(ownerMember);

        FolderEntity product = folder(workspace, demo, "Product");
        FolderEntity engineering = folder(workspace, demo, "Engineering");

        document(workspace, demo, product, "Q3 Product Roadmap",
                "Themes for Q3: collaborative editing polish, mobile, and analytics. Owners and target dates per initiative.");
        document(workspace, demo, product, "Launch Brief — Realtime Comments",
                "Positioning, target users, success metrics, and the rollout plan for inline document comments.");
        document(workspace, demo, engineering, "Architecture Decision Records",
                "ADR-001 CRDT over OT for collaboration. ADR-002 PostgreSQL as the system of record with Redis for presence.");
        document(workspace, demo, engineering, "On-call Runbook",
                "How to triage incidents, restart the collaboration WebSocket nodes, and roll back a deploy.");
        document(workspace, demo, null, "Welcome to DocHub 👋",
                "This is your demo workspace. Create documents, edit them in real time, leave comments, and explore version history.");

        log.info("Demo workspace seeded: workspace={}, sign in with {} using the dev magic link", workspace.getId(), DEMO_EMAIL);
    }

    private FolderEntity folder(WorkspaceEntity workspace, UserEntity owner, String name) {
        FolderEntity folder = new FolderEntity();
        folder.setWorkspace(workspace);
        folder.setName(name);
        folder.setCreatedBy(owner);
        return folders.save(folder);
    }

    private void document(WorkspaceEntity workspace, UserEntity owner, FolderEntity folder, String title, String body) {
        DocumentEntity document = new DocumentEntity();
        document.setWorkspace(workspace);
        document.setFolder(folder);
        document.setTitle(title);
        document.setSearchableText(body);
        document.setCreatedBy(owner);
        document.setUpdatedBy(owner);
        documents.save(document);
    }
}
