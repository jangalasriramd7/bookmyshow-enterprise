package com.bms.catalog;
import org.springframework.data.mongodb.repository.MongoRepository;
interface ProjectionInboxRepository extends MongoRepository<ProjectionInbox,String> {}
