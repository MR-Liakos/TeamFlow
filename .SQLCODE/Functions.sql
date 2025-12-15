--gia na mpei h metavlith
CREATE EXTENSION IF NOT EXISTS pgcrypto;
-- ============================================
-- 1. LOGIN με Token (ΧΩΡΙΣ Encryption Key)
-- ============================================
CREATE OR REPLACE FUNCTION login_user(
    IN p_email VARCHAR,
    IN p_password VARCHAR,
    OUT p_success BOOLEAN,
    OUT p_user_id BIGINT,
    OUT p_token VARCHAR,
    OUT p_username VARCHAR
)
RETURNS RECORD
LANGUAGE plpgsql
AS $$
DECLARE
    v_token VARCHAR(500);
BEGIN
    -- Έλεγχος email + hashed password
    SELECT id, name
    INTO p_user_id, p_username
    FROM "Users"
    WHERE email = p_email
      AND password = crypt(p_password, password);

    IF p_user_id IS NOT NULL THEN
        v_token := encode(gen_random_bytes(32), 'hex')
                   || '_' ||
                   extract(epoch from CURRENT_TIMESTAMP)::TEXT;

        INSERT INTO auth("user", token, created_at, expires_at)
        VALUES (
            p_user_id,
            v_token,
            CURRENT_TIMESTAMP,
            CURRENT_TIMESTAMP + INTERVAL '7 days'
        )
        ON CONFLICT("user") DO UPDATE
        SET token = EXCLUDED.token,
            created_at = EXCLUDED.created_at,
            expires_at = EXCLUDED.expires_at;

        p_success := TRUE;
        p_token := v_token;

    ELSE
        p_success := FALSE;
        p_user_id := NULL;
        p_username := NULL;
        p_token := NULL;
    END IF;
END;
$$;




-- ============================================
-- 2. VALIDATE TOKEN 
-- ============================================
CREATE OR REPLACE FUNCTION validate_token(
    p_token VARCHAR,
    OUT p_valid BOOLEAN,
    OUT p_user_id BIGINT,
    OUT p_email VARCHAR,
    OUT p_username VARCHAR
)
RETURNS RECORD
LANGUAGE plpgsql
AS $$
BEGIN
    SELECT 
        a."user",
        u.email,
        u.name
    INTO 
        p_user_id,
        p_email,
        p_username
    FROM auth a
    INNER JOIN "Users" u ON u.id = a."user"
    WHERE a.token = p_token 
      AND a.expires_at > CURRENT_TIMESTAMP;

    IF p_user_id IS NOT NULL THEN
        p_valid := TRUE;
    ELSE
        p_valid := FALSE;
        p_user_id := NULL;
        p_email := NULL;
        p_username := NULL;
    END IF;
END;
$$;







-- ============================================
-- 3. DELETE TOKEN (Logout)
-- ============================================
-- Διαγράφει ένα token από τον πίνακα auth
CREATE OR REPLACE FUNCTION delete_token(p_token VARCHAR)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
    DELETE FROM auth WHERE token = p_token;
END;
$$;










-- ============================================
-- REGISTER USER
-- ============================================

CREATE OR REPLACE FUNCTION register_user(
    IN p_username VARCHAR,
    IN p_email VARCHAR,
    IN p_password VARCHAR,
    OUT p_success BOOLEAN,
    OUT p_user_id BIGINT,
    OUT p_token VARCHAR,
    OUT p_created_at TIMESTAMP,
    OUT p_error_message VARCHAR
) RETURNS RECORD
LANGUAGE plpgsql
AS $$
DECLARE
    v_user_id BIGINT;
    v_token VARCHAR(500);
    v_email_exists BOOLEAN;
BEGIN
    -- Έλεγχος μόνο για duplicate email
    SELECT EXISTS(SELECT 1 FROM "Users" WHERE email = p_email) INTO v_email_exists;

    IF v_email_exists THEN
        p_success := FALSE;
        p_error_message := 'Email already exists';
        RETURN;
    END IF;

    -- Validation email
    IF p_email !~ '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$' THEN
        p_success := FALSE;
        p_error_message := 'Invalid email format';
        RETURN;
    END IF;

    -- Validation password & username
    IF LENGTH(p_password) < 6 THEN
        p_success := FALSE;
        p_error_message := 'Password must be at least 6 characters';
        RETURN;
    END IF;

    IF LENGTH(p_username) < 3 THEN
        p_success := FALSE;
        p_error_message := 'Username must be at least 3 characters';
        RETURN;
    END IF;

    BEGIN
        -- Δημιουργία νέου χρήστη με hashed password
        INSERT INTO "Users" (name, email, password, created_at)
        VALUES (p_username, p_email, crypt(p_password, gen_salt('bf')), CURRENT_TIMESTAMP)
        RETURNING id, created_at INTO v_user_id, p_created_at;

        -- Δημιουργία token
        v_token := encode(gen_random_bytes(32), 'hex') || '_' || extract(epoch from CURRENT_TIMESTAMP)::TEXT;

        -- Αποθήκευση session
        INSERT INTO auth("user", token, created_at, expires_at)
        VALUES (v_user_id, v_token, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 days');

        p_success := TRUE;
        p_user_id := v_user_id;
        p_token := v_token;
        p_error_message := NULL;

    EXCEPTION WHEN OTHERS THEN
        p_success := FALSE;
        p_error_message := 'Database error: ' || SQLERRM;
    END;
END;
$$;












-- function gia allagh username
CREATE OR REPLACE FUNCTION change_username(
    p_user_id BIGINT,
    p_new_username VARCHAR,
    OUT p_success BOOLEAN,
    OUT p_error_message VARCHAR
)
RETURNS RECORD
LANGUAGE plpgsql
AS $$
BEGIN
    IF LENGTH(p_new_username) < 3 THEN
        p_success := FALSE;
        p_error_message := 'Username must be at least 3 characters';
        RETURN;
    END IF;

    UPDATE "Users"
    SET name = p_new_username
    WHERE id = p_user_id;

    IF FOUND THEN
        p_success := TRUE;
        p_error_message := NULL;
    ELSE
        p_success := FALSE;
        p_error_message := 'User not found';
    END IF;
END;
$$;









-- function gia allagh password
CREATE OR REPLACE FUNCTION change_password(
    p_user_id BIGINT,
    p_new_password VARCHAR,
    OUT p_success BOOLEAN,
    OUT p_error_message VARCHAR
)
RETURNS RECORD
LANGUAGE plpgsql
AS $$
BEGIN
    IF LENGTH(p_new_password) < 6 THEN
        p_success := FALSE;
        p_error_message := 'Password must be at least 6 characters';
        RETURN;
    END IF;

    UPDATE "Users"
    SET password = crypt(p_new_password, gen_salt('bf'))
    WHERE id = p_user_id;

    IF FOUND THEN
        p_success := TRUE;
        p_error_message := NULL;
    ELSE
        p_success := FALSE;
        p_error_message := 'User not found';
    END IF;
END;
$$;











-- function gia allagh email
CREATE OR REPLACE FUNCTION change_email(
    p_user_id BIGINT,
    p_new_email VARCHAR,
    OUT p_success BOOLEAN,
    OUT p_error_message VARCHAR
)
RETURNS RECORD
LANGUAGE plpgsql
AS $$
DECLARE
    v_email_exists BOOLEAN;
BEGIN
    -- Έλεγχος αν υπάρχει ήδη το email
    SELECT EXISTS(SELECT 1 FROM "Users" WHERE email = p_new_email AND id <> p_user_id)
    INTO v_email_exists;

    IF v_email_exists THEN
        p_success := FALSE;
        p_error_message := 'Email already in use';
        RETURN;
    END IF;

    -- Validation email format
    IF p_new_email !~ '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$' THEN
        p_success := FALSE;
        p_error_message := 'Invalid email format';
        RETURN;
    END IF;

    UPDATE "Users"
    SET email = p_new_email
    WHERE id = p_user_id;

    IF FOUND THEN
        p_success := TRUE;
        p_error_message := NULL;
    ELSE
        p_success := FALSE;
        p_error_message := 'User not found';
    END IF;
END;
$$;









-- Διαγραφή χρήστη με βάση το user_id
CREATE OR REPLACE FUNCTION delete_user(p_user_id BIGINT)
RETURNS BOOLEAN AS $$
DECLARE
    v_project_ids BIGINT[];
    v_project_id BIGINT;
    v_project_name VARCHAR(255);
BEGIN
    -- Βρες όλα τα projects όπου ο user είναι owner
    SELECT ARRAY_AGG(pm."project_id")
    INTO v_project_ids
    FROM "ProjectMembers" pm
    WHERE pm."user_id" = p_user_id 
    AND pm."role" = 'owner';

    -- Αν υπάρχουν projects με owner αυτόν τον user
    IF v_project_ids IS NOT NULL THEN
        -- Διάγραψε κάθε project (και log το)
        FOREACH v_project_id IN ARRAY v_project_ids
        LOOP
            -- Πάρε το όνομα του project για το log
            SELECT "name" INTO v_project_name
            FROM "Projects"
            WHERE "id" = v_project_id;
            
            -- Διάγραψε το project (CASCADE θα διαγράψει ProjectMembers, Tasks, Invitations)
            DELETE FROM "Projects" WHERE "id" = v_project_id;
            
            RAISE NOTICE 'Deleted project % (ID: %) owned by user %', 
                v_project_name, v_project_id, p_user_id;
        END LOOP;
    ELSE
        RAISE NOTICE 'User % is not owner of any projects', p_user_id;
    END IF;

    -- Τώρα διάγραψε τον user (CASCADE θα διαγράψει auth, SET NULL στα Tasks/Logs)
    DELETE FROM "Users" WHERE "id" = p_user_id;
    
    IF FOUND THEN
        RAISE NOTICE 'User % deleted successfully', p_user_id;
        RETURN TRUE;
    ELSE
        RAISE NOTICE 'User % not found', p_user_id;
        RETURN FALSE;
    END IF;

EXCEPTION
    WHEN OTHERS THEN
        RAISE NOTICE 'Error deleting user %: %', p_user_id, SQLERRM;
        RETURN FALSE;
END;
$$ LANGUAGE plpgsql;








-- gia dimiourgia project
CREATE OR REPLACE FUNCTION create_project(
    p_user_id BIGINT,
    p_name VARCHAR,
    p_description VARCHAR,
    p_status VARCHAR,
    p_color VARCHAR
) RETURNS BIGINT AS $$
DECLARE
    v_project_id BIGINT;
BEGIN
    -- Δημιουργούμε το project
    INSERT INTO "Projects" (name, description, status, created_at, color)
    VALUES (p_name, p_description, p_status, now(), p_color)
    RETURNING id INTO v_project_id;

    -- Προσθέτουμε τον δημιουργό ως Owner
    INSERT INTO "ProjectMembers" (project_id, user_id, role, added_at)
    VALUES (v_project_id, p_user_id, 'owner', now());

    RETURN v_project_id;
END;
$$ LANGUAGE plpgsql;











-- epistrefe iola ta project opou o user einai meros

CREATE OR REPLACE FUNCTION get_user_projects(p_user_id BIGINT)
RETURNS TABLE (
    project_id BIGINT,
    project_name VARCHAR,
    project_description VARCHAR,
    project_status VARCHAR,
    project_color VARCHAR,
    role VARCHAR,
    member_count BIGINT,
    task_count BIGINT
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        p.id AS project_id,
        p.name AS project_name,
        p.description AS project_description,
        p.status AS project_status,
        p.color AS project_color,
        pm.role AS role,
        -- Μέτρηση μελών
        (SELECT COUNT(*) FROM "ProjectMembers" pm2 WHERE pm2.project_id = p.id) AS member_count,
        -- Μέτρηση tasks
        (SELECT COUNT(*) FROM "Tasks" t WHERE t.project_id = p.id) AS task_count
    FROM "Projects" p
    JOIN "ProjectMembers" pm ON pm.project_id = p.id
    WHERE pm.user_id = p_user_id;
END;
$$ LANGUAGE plpgsql;










-- epistrefei ola ta member tou project
CREATE OR REPLACE FUNCTION get_project_members(p_project_id BIGINT)
RETURNS TABLE(
    member_id BIGINT,
    user_id BIGINT,
    user_name VARCHAR,
    user_email VARCHAR,
    role VARCHAR,
    added_at TIMESTAMP
) AS $$
BEGIN
    RETURN QUERY
    SELECT pm.id, pm.user_id, u.name, u.email, pm.role, pm.added_at
    FROM "ProjectMembers" pm
    JOIN "Users" u ON pm.user_id = u.id
    WHERE pm.project_id = p_project_id
    ORDER BY pm.added_at;
END;
$$ LANGUAGE plpgsql;











-- Updated get_project_tasks function
CREATE OR REPLACE FUNCTION get_project_tasks(p_project_id BIGINT)
RETURNS TABLE (
    id BIGINT,
    project_id BIGINT,
    title VARCHAR(255),
    description TEXT,
    status VARCHAR(255),
    priority VARCHAR(255),
    created_by_name VARCHAR(255),
    created_by_id BIGINT,
    assigned_to_name VARCHAR(255),
    assigned_to_id BIGINT,
    due_date DATE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    label VARCHAR(255)
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        t.id,
        t.project_id,
        t.title,
        t.description,
        t.status,
        t.priority,
        u1.name AS created_by_name,
        t.created_by_id,
        u2.name AS assigned_to_name,
        t.assigned_to_id,
        t.due_date,
        t.created_at,
        t.updated_at,
        t.label
    FROM "Tasks" t
    LEFT JOIN "Users" u1 ON t.created_by_id = u1.id
    LEFT JOIN "Users" u2 ON t.assigned_to_id = u2.id
    WHERE t.project_id = p_project_id
    ORDER BY t.created_at DESC;
END;
$$ LANGUAGE plpgsql;









-- Updated create_task function
CREATE OR REPLACE FUNCTION create_task(
    p_project_id BIGINT,
    p_title VARCHAR(255),
    p_description TEXT,
    p_status VARCHAR(255),
    p_priority VARCHAR(255),
    p_created_by_id BIGINT,
    p_assigned_to_id BIGINT DEFAULT NULL,
    p_due_date DATE DEFAULT NULL,
    p_label VARCHAR(255) DEFAULT NULL
)
RETURNS TABLE (
    id BIGINT,
    project_id BIGINT,
    title VARCHAR(255),
    description TEXT,
    status VARCHAR(255),
    priority VARCHAR(255),
    created_by_name VARCHAR(255),
    created_by_id BIGINT,
    assigned_to_name VARCHAR(255),
    assigned_to_id BIGINT,
    due_date DATE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    label VARCHAR(255)
) AS $$
DECLARE
    v_new_task_id BIGINT;
BEGIN
    -- Insert the new task
    INSERT INTO "Tasks" (
        project_id,
        title,
        description,
        status,
        priority,
        created_by,
        created_by_id,
        assigned_to,
        assigned_to_id,
        due_date,
        created_at,
        updated_at,
        label
    ) 
    SELECT 
        p_project_id,
        p_title,
        p_description,
        p_status,
        p_priority,
        u1.name,
        p_created_by_id,
        u2.name,
        p_assigned_to_id,
        p_due_date,
        NOW(),
        NOW(),
        p_label
    FROM "Users" u1
    LEFT JOIN "Users" u2 ON u2.id = p_assigned_to_id
    WHERE u1.id = p_created_by_id
    RETURNING "Tasks".id INTO v_new_task_id;
    
    -- Return the created task with names
    RETURN QUERY
    SELECT 
        t.id,
        t.project_id,
        t.title,
        t.description,
        t.status,
        t.priority,
        u1.name AS created_by_name,
        t.created_by_id,
        u2.name AS assigned_to_name,
        t.assigned_to_id,
        t.due_date,
        t.created_at,
        t.updated_at,
        t.label
    FROM "Tasks" t
    LEFT JOIN "Users" u1 ON t.created_by_id = u1.id
    LEFT JOIN "Users" u2 ON t.assigned_to_id = u2.id
    WHERE t.id = v_new_task_id;
END;
$$ LANGUAGE plpgsql;








-- Function για update του task status
CREATE OR REPLACE FUNCTION update_task_status(
    p_task_id BIGINT,
    p_new_status VARCHAR(255),
    p_updated_by_id BIGINT
)
RETURNS TABLE (
    id BIGINT,
    project_id BIGINT,
    title VARCHAR(255),
    description TEXT,
    status VARCHAR(255),
    priority VARCHAR(255),
    created_by_name VARCHAR(255),
    created_by_id BIGINT,
    assigned_to_name VARCHAR(255),
    assigned_to_id BIGINT,
    due_date DATE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    label VARCHAR(255)
) AS $$
BEGIN
    -- Update the task status and updated_at
    UPDATE "Tasks"
    SET 
        status = p_new_status,
        updated_at = NOW()
    WHERE "Tasks".id = p_task_id;
    
    -- Return the updated task with names
    RETURN QUERY
    SELECT 
        t.id,
        t.project_id,
        t.title,
        t.description,
        t.status,
        t.priority,
        u1.name AS created_by_name,
        t.created_by_id,
        u2.name AS assigned_to_name,
        t.assigned_to_id,
        t.due_date,
        t.created_at,
        t.updated_at,
        t.label
    FROM "Tasks" t
    LEFT JOIN "Users" u1 ON t.created_by_id = u1.id
    LEFT JOIN "Users" u2 ON t.assigned_to_id = u2.id
    WHERE t.id = p_task_id;
END;
$$ LANGUAGE plpgsql;












-- Function για δημιουργία νέας πρόσκλησης
CREATE OR REPLACE FUNCTION create_invitation(
    p_project_id BIGINT,
    p_email VARCHAR(255),
    p_invited_by BIGINT
)
RETURNS TABLE(
    invitation_id BIGINT,
    token VARCHAR(255),
    message TEXT
) AS $$
DECLARE
    v_token VARCHAR(255);
    v_invitation_id BIGINT;
    v_user_exists BOOLEAN;
    v_is_member BOOLEAN;
BEGIN
    -- Έλεγχος αν υπάρχει ήδη ο χρήστης
    SELECT EXISTS(SELECT 1 FROM "Users" WHERE email = p_email) INTO v_user_exists;
    
    -- Έλεγχος αν είναι ήδη μέλος του project
    IF v_user_exists THEN
        SELECT EXISTS(
            SELECT 1 FROM "ProjectMembers" pm
            JOIN "Users" u ON pm.user_id = u.id
            WHERE pm.project_id = p_project_id AND u.email = p_email
        ) INTO v_is_member;
        
        IF v_is_member THEN
            RETURN QUERY SELECT NULL::BIGINT, NULL::VARCHAR, 'User is already a member of this project'::TEXT;
            RETURN;
        END IF;
    END IF;
    
    -- Έλεγχος αν υπάρχει ήδη pending invitation
    IF EXISTS(
        SELECT 1 FROM "Invitations" 
        WHERE project_id = p_project_id 
        AND email = p_email 
        AND status = 'pending'
    ) THEN
        RETURN QUERY SELECT NULL::BIGINT, NULL::VARCHAR, 'Pending invitation already exists for this email'::TEXT;
        RETURN;
    END IF;
    
    -- Δημιουργία unique token
    v_token := encode(gen_random_bytes(32), 'hex');
    
    -- Εισαγωγή της πρόσκλησης
    INSERT INTO "Invitations"(project_id, email, token, status, sent_at)
    VALUES (p_project_id, p_email, v_token, 'pending', NOW())
    RETURNING id INTO v_invitation_id;
    
    RETURN QUERY SELECT v_invitation_id, v_token, 'Invitation created successfully'::TEXT;
END;
$$ LANGUAGE plpgsql;











-- Function για αποδοχή πρόσκλησης (FIXED)
CREATE OR REPLACE FUNCTION accept_invitation(
    p_token VARCHAR(255),
    p_user_id BIGINT
)
RETURNS TABLE(
    success BOOLEAN,
    message TEXT,
    project_id BIGINT
) AS $$
DECLARE
    v_invitation_id BIGINT;
    v_project_id BIGINT;
    v_email VARCHAR(255);
    v_user_email VARCHAR(255);
    v_status VARCHAR(255);
BEGIN
    -- Εύρεση της πρόσκλησης
    SELECT i.id, i.project_id, i.email, i.status 
    INTO v_invitation_id, v_project_id, v_email, v_status
    FROM "Invitations" i
    WHERE i.token = p_token;
    
    -- Έλεγχος αν υπάρχει η πρόσκληση
    IF v_invitation_id IS NULL THEN
        RETURN QUERY SELECT FALSE, 'Invalid invitation token'::TEXT, NULL::BIGINT;
        RETURN;
    END IF;
    
    -- Έλεγχος αν έχει ήδη γίνει accept
    IF v_status = 'accepted' THEN
        RETURN QUERY SELECT FALSE, 'Invitation has already been accepted'::TEXT, v_project_id;
        RETURN;
    END IF;
    
    -- Έλεγχος αν το email του user ταιριάζει με το email της πρόσκλησης
    SELECT u.email INTO v_user_email FROM "Users" u WHERE u.id = p_user_id;
    
    IF v_user_email != v_email THEN
        RETURN QUERY SELECT FALSE, 'Invitation email does not match user email'::TEXT, NULL::BIGINT;
        RETURN;
    END IF;
    
    -- Έλεγχος αν είναι ήδη μέλος
    IF EXISTS(
        SELECT 1 FROM "ProjectMembers" pm
        WHERE pm.project_id = v_project_id AND pm.user_id = p_user_id
    ) THEN
        -- Update invitation status ακόμα κι αν είναι ήδη μέλος
        UPDATE "Invitations" i
        SET status = 'accepted', accepted_at = NOW()
        WHERE i.id = v_invitation_id;
        
        RETURN QUERY SELECT TRUE, 'User is already a member of this project'::TEXT, v_project_id;
        RETURN;
    END IF;
    
    -- Προσθήκη του user στο project ως member
    INSERT INTO "ProjectMembers"(project_id, user_id, role, added_at)
    VALUES (v_project_id, p_user_id, 'member', NOW());
    
    -- Update της πρόσκλησης
    UPDATE "Invitations" i
    SET status = 'accepted', accepted_at = NOW()
    WHERE i.id = v_invitation_id;
    
    RETURN QUERY SELECT TRUE, 'Invitation accepted successfully'::TEXT, v_project_id;
END;
$$ LANGUAGE plpgsql;










-- Function για απόρριψη/ακύρωση πρόσκλησης (FIXED)
CREATE OR REPLACE FUNCTION decline_invitation(
    p_token VARCHAR(255),
    p_user_id BIGINT DEFAULT NULL
)
RETURNS TABLE(
    success BOOLEAN,
    message TEXT
) AS $$
DECLARE
    v_invitation_id BIGINT;
    v_email VARCHAR(255);
    v_user_email VARCHAR(255);
    v_status VARCHAR(255);
BEGIN
    -- Εύρεση της πρόσκλησης
    SELECT i.id, i.email, i.status 
    INTO v_invitation_id, v_email, v_status
    FROM "Invitations" i
    WHERE i.token = p_token;
    
    -- Έλεγχος αν υπάρχει η πρόσκληση
    IF v_invitation_id IS NULL THEN
        RETURN QUERY SELECT FALSE, 'Invalid invitation token'::TEXT;
        RETURN;
    END IF;
    
    -- Έλεγχος αν έχει ήδη γίνει accept
    IF v_status = 'accepted' THEN
        RETURN QUERY SELECT FALSE, 'Cannot decline an accepted invitation'::TEXT;
        RETURN;
    END IF;
    
    -- Αν δόθηκε user_id, έλεγχος αν το email ταιριάζει
    IF p_user_id IS NOT NULL THEN
        SELECT u.email INTO v_user_email FROM "Users" u WHERE u.id = p_user_id;
        
        IF v_user_email != v_email THEN
            RETURN QUERY SELECT FALSE, 'Invitation email does not match user email'::TEXT;
            RETURN;
        END IF;
    END IF;
    
    -- Διαγραφή της πρόσκλησης
    DELETE FROM "Invitations" i WHERE i.id = v_invitation_id;
    
    RETURN QUERY SELECT TRUE, 'Invitation declined successfully'::TEXT;
END;
$$ LANGUAGE plpgsql;









-- Function για λήψη όλων των pending invitations ενός project
CREATE OR REPLACE FUNCTION get_project_invitations(
    p_project_id BIGINT
)
RETURNS TABLE(
    invitation_id BIGINT,
    email VARCHAR(255),
    sent_at TIMESTAMP,
    status VARCHAR(255)
) AS $$
BEGIN
    RETURN QUERY
    SELECT id, email, sent_at, status
    FROM "Invitations"
    WHERE project_id = p_project_id
    ORDER BY sent_at DESC;
END;
$$ LANGUAGE plpgsql;








-- Function για λήψη των invitations ενός χρήστη (με βάση το email) (FIXED)
CREATE OR REPLACE FUNCTION get_user_invitations(
    p_email VARCHAR(255)
)
RETURNS TABLE(
    invitation_id BIGINT,
    project_id BIGINT,
    project_name VARCHAR(255),
    token VARCHAR(255),
    sent_at TIMESTAMP,
    status VARCHAR(255)
)
 AS $$
BEGIN
    RETURN QUERY
    SELECT i.id, i.project_id, p.name, i.token, i.sent_at, i.status
    FROM "Invitations" i
    JOIN "Projects" p ON i.project_id = p.id
    WHERE i.email = p_email
    ORDER BY i.sent_at DESC;
END;
$$ LANGUAGE plpgsql;






CREATE OR REPLACE FUNCTION delete_task_if_member(
    p_task_id BIGINT,
    p_user_id BIGINT
)
RETURNS VOID AS $$
BEGIN
    -- Έλεγχος αν ο χρήστης ανήκει στην ομάδα του project του task
    IF NOT EXISTS (
        SELECT 1
        FROM "Tasks" t
        JOIN "ProjectMembers" pm
            ON pm.project_id = t.project_id
        WHERE t.id = p_task_id
          AND pm.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'User % is not a member of the project for task %',
            p_user_id, p_task_id;
    END IF;

    -- Διαγραφή task
    DELETE FROM "Tasks"
    WHERE id = p_task_id;
END;
$$ LANGUAGE plpgsql;






-- gia allagei role se ena project
CREATE OR REPLACE FUNCTION change_member_role(
    p_acting_user_id BIGINT,
    p_target_user_id BIGINT,
    p_project_id BIGINT,
    p_new_role VARCHAR
)
RETURNS TABLE(p_success BOOLEAN, p_error_message TEXT) AS $$
DECLARE
    acting_role VARCHAR;
    target_role VARCHAR;
BEGIN
    SELECT role INTO acting_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_acting_user_id;

    IF acting_role IS NULL THEN
        RETURN QUERY SELECT false, 'Acting user is not a member of this project';
    END IF;

    SELECT role INTO target_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_target_user_id;

    IF target_role IS NULL THEN
        RETURN QUERY SELECT false, 'Target user not found in project';
    END IF;

    IF acting_role = 'owner' THEN
        UPDATE "ProjectMembers"
        SET role = p_new_role
        WHERE project_id = p_project_id AND user_id = p_target_user_id;
        RETURN QUERY SELECT true, NULL;
    ELSIF acting_role = 'admin' THEN
        IF target_role IN ('member','viewer') THEN
            UPDATE "ProjectMembers"
            SET role = p_new_role
            WHERE project_id = p_project_id AND user_id = p_target_user_id;
            RETURN QUERY SELECT true, NULL;
        ELSE
            RETURN QUERY SELECT false, 'Admins cannot modify owners or other admins';
        END IF;
    ELSE
        RETURN QUERY SELECT false, 'Only owners or admins can modify roles';
    END IF;
END;
$$ LANGUAGE plpgsql;











--gia na kanei kick atoma
CREATE OR REPLACE FUNCTION kick_member(
    p_acting_user_id BIGINT,
    p_target_user_id BIGINT,
    p_project_id BIGINT
)
RETURNS TABLE(p_success BOOLEAN, p_error_message TEXT) AS $$
DECLARE
    acting_role VARCHAR;
    target_role VARCHAR;
BEGIN
    -- Ρόλος του χρήστη που κάνει την ενέργεια
    SELECT role INTO acting_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_acting_user_id;

    IF acting_role IS NULL THEN
        RETURN QUERY SELECT false, 'Acting user is not a member of this project';
    END IF;

    -- Ρόλος του χρήστη που θα φύγει
    SELECT role INTO target_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_target_user_id;

    IF target_role IS NULL THEN
        RETURN QUERY SELECT false, 'Target user not found in project';
    END IF;

    -- Logic δικαιωμάτων
    IF acting_role = 'owner' THEN
        DELETE FROM "ProjectMembers"
        WHERE project_id = p_project_id AND user_id = p_target_user_id;
        RETURN QUERY SELECT true, NULL;

    ELSIF acting_role = 'admin' THEN
        IF target_role IN ('member','viewer') THEN
            DELETE FROM "ProjectMembers"
            WHERE project_id = p_project_id AND user_id = p_target_user_id;
            RETURN QUERY SELECT true, NULL;
        ELSE
            RETURN QUERY SELECT false, 'Admins cannot kick owners or other admins';
        END IF;

    ELSE
        RETURN QUERY SELECT false, 'Only owners or admins can kick members';
    END IF;
END;
$$ LANGUAGE plpgsql;







-- allagh project name
CREATE OR REPLACE FUNCTION change_project_name(
    p_user_id BIGINT,
    p_project_id BIGINT,
    p_new_name VARCHAR
)
RETURNS TABLE(p_success BOOLEAN, p_error_message TEXT) AS $$
DECLARE
    user_role VARCHAR;
BEGIN
    -- Έλεγχος ρόλου χρήστη
    SELECT role INTO user_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_user_id;

    IF user_role IS NULL THEN
        RETURN QUERY SELECT false, 'User is not a member of this project';
        RETURN;
    END IF;

    IF user_role <> 'owner' THEN
        RETURN QUERY SELECT false, 'Only owners can rename the project';
        RETURN;
    END IF;

    -- Αλλαγή ονόματος
    UPDATE "Projects"
    SET name = p_new_name
    WHERE id = p_project_id;

    RETURN QUERY SELECT true, NULL;
END;
$$ LANGUAGE plpgsql;










-- delete project
CREATE OR REPLACE FUNCTION delete_project(
    p_user_id BIGINT,
    p_project_id BIGINT
)
RETURNS TABLE(p_success BOOLEAN, p_error_message TEXT) AS $$
DECLARE
    user_role VARCHAR;
BEGIN
    -- Έλεγχος ρόλου χρήστη
    SELECT role INTO user_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_user_id;

    IF user_role IS NULL THEN
        RETURN QUERY SELECT false, 'User is not a member of this project';
        RETURN;
    END IF;

    IF user_role <> 'owner' THEN
        RETURN QUERY SELECT false, 'Only owners can delete the project';
        RETURN;
    END IF;

    -- Διαγραφή μελών
    DELETE FROM "ProjectMembers"
    WHERE project_id = p_project_id;

    -- Διαγραφή tasks
    DELETE FROM "Tasks"
    WHERE project_id = p_project_id;

    -- Διαγραφή invitations
    DELETE FROM "Invitations"
    WHERE project_id = p_project_id;

    -- Τέλος: διαγραφή project
    DELETE FROM "Projects"
    WHERE id = p_project_id;

    RETURN QUERY SELECT true, NULL;
END;
$$ LANGUAGE plpgsql;














CREATE OR REPLACE FUNCTION leave_team(p_user_id BIGINT, p_project_id BIGINT)
RETURNS VOID AS $$
BEGIN
DELETE FROM "ProjectMembers"
WHERE "user_id" = p_user_id
  AND "project_id" = p_project_id;
END;
$$ LANGUAGE plpgsql;






-- arxeiothetei to project
CREATE OR REPLACE FUNCTION archive_project(
    p_project_id BIGINT,
    p_user_id BIGINT
) RETURNS BOOLEAN AS $$
DECLARE
    v_role VARCHAR(255);
BEGIN
    -- Get user role
    SELECT role INTO v_role
    FROM "ProjectMembers"
    WHERE project_id = p_project_id AND user_id = p_user_id
    LIMIT 1;

    -- User not in project
    IF v_role IS NULL THEN
        RETURN FALSE;
    END IF;

    -- Only owner or admin can archive
    IF v_role NOT IN ('owner', 'admin') THEN
        RETURN FALSE;
    END IF;

    -- Update project status
    UPDATE "Projects"
    SET status = 'archived'
    WHERE id = p_project_id;

    RETURN TRUE;
END;
$$ LANGUAGE plpgsql;







CREATE OR REPLACE FUNCTION unarchive_project(
    p_project_id BIGINT,
    p_user_id BIGINT
)
RETURNS BOOLEAN AS $$
DECLARE
    v_exists INT;
BEGIN
    -- Check if user is member of the project
    SELECT COUNT(*) INTO v_exists
    FROM "ProjectMembers"
    WHERE project_id = p_project_id
      AND user_id = p_user_id;

    IF v_exists = 0 THEN
        RETURN FALSE;
    END IF;

    -- Update project status to onProgress
    UPDATE "Projects"
    SET status = 'onProgress'
    WHERE id = p_project_id;

    -- Successfully unarchived
    RETURN TRUE;
END;
$$ LANGUAGE plpgsql;






-- logs function

CREATE OR REPLACE FUNCTION audit_trigger_func()
RETURNS TRIGGER AS $$
DECLARE
    v_old_data jsonb;
    v_new_data jsonb;
    v_record_id BIGINT;
    v_changed_by BIGINT;
BEGIN
    -- Παίρνουμε το user_id από session variable (αν υπάρχει)
    BEGIN
        v_changed_by := current_setting('app.current_user_id')::BIGINT;
    EXCEPTION
        WHEN OTHERS THEN
            v_changed_by := NULL;
    END;

    -- Καθορίζουμε τα δεδομένα ανάλογα με το operation
    IF (TG_OP = 'DELETE') THEN
        v_old_data := row_to_json(OLD)::jsonb;
        v_new_data := NULL;
        v_record_id := OLD.id;
        
    ELSIF (TG_OP = 'UPDATE') THEN
        v_old_data := row_to_json(OLD)::jsonb;
        v_new_data := row_to_json(NEW)::jsonb;
        v_record_id := NEW.id;
        
    ELSIF (TG_OP = 'INSERT') THEN
        v_old_data := NULL;
        v_new_data := row_to_json(NEW)::jsonb;
        v_record_id := NEW.id;
        
    END IF;

    -- Insert στο Logs table
    INSERT INTO "Logs" (
        "table_name",
        "operation",
        "record_id",
        "old_data",
        "new_data",
        "changed_at",
        "changed_by"
    ) VALUES (
        TG_TABLE_NAME,
        TG_OP,
        v_record_id,
        v_old_data,
        v_new_data,
        NOW(),
        v_changed_by
    );

    -- Επιστροφή της κατάλληλης τιμής
    IF (TG_OP = 'DELETE') THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$ LANGUAGE plpgsql;



-- epistrefei ola ta logs
CREATE OR REPLACE FUNCTION get_logs()
RETURNS TABLE (
    id BIGINT,
    table_name TEXT,
    operation TEXT,
    record_id BIGINT,
    old_data jsonb,
    new_data jsonb,
    changed_at TIMESTAMP,
    changed_by BIGINT
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        l.id,
        l.table_name,
        l.operation,
        l.record_id,
        l.old_data,
        l.new_data,
        l.changed_at,
        l.changed_by
    FROM "Logs" l
    ORDER BY l.changed_at DESC;
END;
$$ LANGUAGE plpgsql;



-- Βήμα 5: Δημιουργούμε τα triggers
CREATE TRIGGER audit_users_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "Users"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();

CREATE TRIGGER audit_projects_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "Projects"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();

CREATE TRIGGER audit_projectmembers_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "ProjectMembers"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();

CREATE TRIGGER audit_invitations_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "Invitations"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();

CREATE TRIGGER audit_tasks_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "Tasks"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();

CREATE TRIGGER audit_auth_trigger
    AFTER INSERT OR UPDATE OR DELETE ON "auth"
    FOR EACH ROW EXECUTE FUNCTION audit_trigger_func();
