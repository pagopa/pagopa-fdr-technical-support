package it.gov.pagopa.fdrtechsupport.config;

import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class BlobClientProducer {

  @ConfigProperty(name = "blob-storage.fdr.connection-string")
  String blobConnectionString;

  @Produces
  @ApplicationScoped
  public BlobServiceClient createBlobServiceClient() {

    return new BlobServiceClientBuilder()
        .connectionString(blobConnectionString)
        .buildClient();
  }
}