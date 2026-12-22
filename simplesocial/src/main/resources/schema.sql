-- H2 runs this before Hibernate updates the schema. Only legacy posts have draft.
EXECUTE IMMEDIATE CASE WHEN EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = 'PUBLIC' AND table_name = 'POSTS' AND column_name = 'DRAFT'
) THEN 'ALTER TABLE posts ADD COLUMN IF NOT EXISTS status varchar(20) DEFAULT ''PUBLISHED'' NOT NULL
        USING CASE WHEN draft THEN ''DRAFT'' ELSE ''PUBLISHED'' END'
  ELSE 'ALTER TABLE IF EXISTS posts ADD COLUMN IF NOT EXISTS status varchar(20) DEFAULT ''PUBLISHED'' NOT NULL' END;
ALTER TABLE IF EXISTS posts DROP COLUMN IF EXISTS draft;
