package com.example.aitoolkit.persistence;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** The repository on the in-memory fallback store, whose schema Hibernate creates. */
@SpringBootTest(properties = "database.url=InMemory")
class PackageRepositoryH2IT extends PackageRepositoryContract {

  @Autowired
  PackageRepositoryH2IT(PackageRepository repository) {
    super(repository);
  }
}
