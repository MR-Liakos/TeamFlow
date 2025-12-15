CREATE TABLE "Users"(
    "id" bigserial NOT NULL,
    "name" VARCHAR(255) NOT NULL,
    "email" VARCHAR(255) NOT NULL,
    "password" VARCHAR(255) NOT NULL,
    "created_at" TIMESTAMP(0) WITHOUT TIME ZONE NULL,
    PRIMARY KEY("id"),
    CONSTRAINT "users_email_unique" UNIQUE("email")
);

CREATE INDEX "users_email_id_index" ON "Users"("email", "id");


CREATE TABLE "auth"( 
    "id" bigserial NOT NULL,
    "user" BIGINT NOT NULL,
    "token" VARCHAR(255) NOT NULL,
    "expires_at" DATE NOT NULL,
    "created_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    PRIMARY KEY("id"),
    CONSTRAINT "auth_user_unique" UNIQUE("user"),
    CONSTRAINT "auth_user_foreign" FOREIGN KEY("user")
        REFERENCES "Users"("id") ON DELETE CASCADE
);


CREATE TABLE "Projects"(
    "id" bigserial NOT NULL,
    "name" VARCHAR(255) NOT NULL,
    "description" VARCHAR(255) NULL,
    "status" VARCHAR(255) CHECK ("status" IN('onProgress','archived')) NOT NULL,
    "created_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    "color" VARCHAR(255) NOT NULL,
    PRIMARY KEY("id")
);


CREATE TABLE "ProjectMembers"(
    "id" bigserial NOT NULL,
    "project_id" BIGINT NOT NULL,
    "user_id" BIGINT NULL,
    "role" VARCHAR(255) CHECK ("role" IN('owner','admin','reviewer','member')) NOT NULL,
    "added_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    PRIMARY KEY("id"),
    CONSTRAINT "projectmembers_user_id_foreign"
        FOREIGN KEY("user_id") REFERENCES "Users"("id") ON DELETE SET NULL,
    CONSTRAINT "projectmembers_project_id_foreign"
        FOREIGN KEY("project_id") REFERENCES "Projects"("id") ON DELETE CASCADE
);



CREATE TABLE "Invitations"(
    "id" bigserial NOT NULL,
    "project_id" BIGINT NOT NULL,
    "email" VARCHAR(255) NOT NULL,
    "token" VARCHAR(255) NOT NULL,
    "status" VARCHAR(255) CHECK ("status" IN('pending','accepted')) NOT NULL,
    "sent_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    "accepted_at" TIMESTAMP(0) WITHOUT TIME ZONE NULL,
    PRIMARY KEY("id"),
    CONSTRAINT "invitations_token_unique" UNIQUE("token"),
    CONSTRAINT "invitations_project_id_foreign"
        FOREIGN KEY("project_id") REFERENCES "Projects"("id") ON DELETE CASCADE
);


CREATE TABLE "Tasks"(
    "id" bigserial NOT NULL,
    "project_id" BIGINT NOT NULL,
    "title" VARCHAR(255) NOT NULL,
    "description" TEXT NOT NULL,
    "status" VARCHAR(255) CHECK ("status" IN('TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE')) NOT NULL,
    "priority" VARCHAR(255) CHECK ("priority" IN('low','medium','high')) NOT NULL,
    "created_by" VARCHAR(255) NOT NULL,
    "created_by_id" BIGINT NULL,
    "assigned_to" VARCHAR(255) NULL,
    "assigned_to_id" BIGINT NULL,
    "due_date" DATE NULL,
    "created_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    "updated_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL,
    "label" VARCHAR(255) NULL,
    PRIMARY KEY("id"),

    CONSTRAINT "tasks_project_id_foreign"
        FOREIGN KEY("project_id") REFERENCES "Projects"("id") ON DELETE CASCADE,

    -- SET NULL για να μην χαλάσουν τα tasks αν σβηστεί user
    CONSTRAINT "tasks_created_by_foreign"
        FOREIGN KEY("created_by_id") REFERENCES "Users"("id") ON DELETE SET NULL,

    CONSTRAINT "tasks_assigned_to_foreign"
        FOREIGN KEY("assigned_to_id") REFERENCES "Users"("id") ON DELETE SET NULL
);



CREATE TABLE "Logs"(
    "id" bigserial NOT NULL,
    "table_name" TEXT NOT NULL,
    "operation" TEXT NOT NULL,
    "record_id" BIGINT NOT NULL,
    "old_data" jsonb NULL,
    "new_data" jsonb NULL,
    "changed_at" TIMESTAMP(0) WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    "changed_by" BIGINT NULL,
    PRIMARY KEY("id"),
    CONSTRAINT "logs_changed_by_foreign"
        FOREIGN KEY("changed_by") REFERENCES "Users"("id") ON DELETE SET NULL
);
