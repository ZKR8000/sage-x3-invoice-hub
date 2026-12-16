-- One database and one owner per service: no service reads another one's tables.
create user intake password 'intake';
create database intake owner intake;
create user matching password 'matching';
create database matching owner matching;
create user x3connector password 'x3connector';
create database x3connector owner x3connector;
create user notification password 'notification';
create database notification owner notification;
