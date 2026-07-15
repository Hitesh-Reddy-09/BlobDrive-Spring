package com.blobdrive.repository;

import com.blobdrive.model.FileDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileRepository extends MongoRepository<FileDocument, String> {

    List<FileDocument> findByOwner(String owner);

    List<FileDocument> findByOwnerAndParentId(String owner, String parentId);

    List<FileDocument> findByOwnerAndParentIdIsNull(String owner);
}
