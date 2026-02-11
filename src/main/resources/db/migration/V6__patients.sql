create table patients (
  patient_id uuid primary key,
  name varchar(100) not null,
  created_at timestamp not null
);