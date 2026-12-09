CREATE TABLE cockpit_students (
  sid varchar(30) PRIMARY KEY,
  name varchar(60),
  dept varchar(80),
  major varchar(120),
  level varchar(30),
  grade varchar(30),
  category varchar(40),
  gender varchar(20),
  nation varchar(30),
  region varchar(60),
  status varchar(30)
);
CREATE INDEX idx_cockpit_students_dept ON cockpit_students(dept);
CREATE INDEX idx_cockpit_students_level ON cockpit_students(level);

CREATE TABLE cockpit_counselors (
  eid varchar(30) PRIMARY KEY,
  name varchar(60),
  gender varchar(20),
  nation varchar(30),
  c_type varchar(60),
  class_type varchar(60),
  unit varchar(80)
);
CREATE INDEX idx_cockpit_counselors_unit ON cockpit_counselors(unit);

CREATE TABLE cockpit_history (
  id varchar(60) PRIMARY KEY,
  scope varchar(80),
  saved_at varchar(40),
  payload jsonb NOT NULL
);
