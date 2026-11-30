-- Migración controlada para la integración Firebase ⇄ ADA.
-- Ejecutar manualmente sobre PostgreSQL antes de desplegar el backend con el
-- nuevo mapeo de Usuario. No ejecutada durante este BUILD.

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'users'
          AND column_name = 'firebase_uid'
    ) THEN
        ALTER TABLE public.users
            ADD COLUMN firebase_uid VARCHAR(128) NULL;
    END IF;
END
$$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'users_firebase_uid_key'
          AND conrelid = 'public.users'::regclass
    ) THEN
        ALTER TABLE public.users
            ADD CONSTRAINT users_firebase_uid_key UNIQUE (firebase_uid);
    END IF;
END
$$;
