package com.uob.tap;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

public final class Models {
 private Models() {}
 public static class Configuration {
  @NotEmpty @Size(max=100) public List<@NotBlank @Size(max=120) String> instruments = new ArrayList<>();
  @NotEmpty @Size(max=100) public List<@NotBlank @Size(max=120) String> modules = new ArrayList<>();
  @NotEmpty @Size(max=100) public List<@NotBlank @Size(max=120) String> componentTypes = new ArrayList<>();
  @NotEmpty @Size(max=100) public List<@NotBlank @Size(max=120) String> environments = new ArrayList<>();
  @NotNull @Size(max=500) @Valid public List<@NotNull Component> components = new ArrayList<>();
 }
 public static class Component {
  @NotBlank @Size(max=100) @NotNull public String id;
  @NotBlank @Size(max=200) @NotNull public String name;
  @NotBlank @Size(max=120) @NotNull public String type;
  @NotBlank @Size(max=120) @NotNull public String module;
  @Size(max=200) @NotNull public String owner = "";
  public boolean shared;
  @NotNull @Size(max=2000) @Valid public List<@NotNull Consumer> consumers = new ArrayList<>();
 }
 public static class Consumer {
  @NotBlank @Size(max=120) @NotNull public String instrument;
  @NotBlank @Size(max=120) @NotNull public String module;
  @NotBlank @Size(max=200) @NotNull public String flow;
  @Size(max=2000) @NotNull public String evidence = "";
  @Size(max=1000) @NotNull public String testIds = "";
 }
 public static class ChangeForm {
  @NotBlank @Size(max=120) @NotNull public String ticketId = "";
  @NotBlank @Size(max=240) @NotNull public String title = "";
  @Pattern(regexp="Defect fix|Implementation|Enhancement|Emergency fix") @NotNull public String type = "Defect fix";
  @Size(max=10000) @NotNull public String summary = "";
  @Size(max=10000) @NotNull public String expectedBehavior = "";
  @Size(max=120) @NotNull public String primaryInstrument = "";
  @Size(max=200) @NotNull public String releaseId = "";
  @NotBlank @Size(max=200) @NotNull public String developer = "";
  @Size(max=200) @NotNull public String qaOwner = "";
  @Size(max=200) @NotNull public String reviewer = "";
  @Size(max=200) @NotNull public String tapVersion = "";
  @Size(max=200) @NotNull public String entity = "";
  @Size(max=1000) @NotNull public String sourceReference = "";
  @Pattern(regexp="Low|Medium|High") @NotNull public String risk = "Medium";
  @Size(max=2000) @NotNull public String riskReason = "";
  @Pattern(regexp="DRAFT|FINAL") @NotNull public String status = "DRAFT";
  @PositiveOrZero public long catalogueRevision;
  @Size(max=5000) @NotNull public String impactNotes = "";
  @Size(max=5000) @NotNull public String exceptionNotes = "";
  @NotNull @Size(max=300) @Valid public List<@NotNull ManifestItem> manifest = new ArrayList<>();
  @NotNull @Size(max=20000) @Valid public List<@NotNull Impact> impacts = new ArrayList<>();
  @NotNull @Size(max=5000) @Valid public List<@NotNull Deployment> deployments = new ArrayList<>();
  @NotNull @Size(max=100) @Valid public List<@NotNull Check> checks = new ArrayList<>();
  @Size(max=3000) @NotNull public String developmentSignoff = "";
  @Size(max=3000) @NotNull public String packagingSignoff = "";
  @Size(max=3000) @NotNull public String qaSignoff = "";
  @Size(max=3000) @NotNull public String releaseSignoff = "";
 }
 public static class ManifestItem {
  @NotBlank @Size(max=100) @NotNull public String componentId;
  @NotBlank @Size(max=200) @NotNull public String name;
  @NotBlank @Size(max=120) @NotNull public String type;
  public boolean shared;
  @Pattern(regexp="Add|Modify|Delete|Dependency") @NotNull public String action = "Modify";
  @Size(max=4000) @NotNull public String description = "";
  @Size(max=1000) @NotNull public String packageFile = "";
  @Size(max=1000) @NotNull public String version = "";
  @Min(1) public int deployOrder = 1;
  @Size(max=4000) @NotNull public String dependencies = "";
  @Size(max=4000) @NotNull public String preservedFixes = "";
  @Size(max=4000) @NotNull public String deploymentSteps = "";
  @Size(max=4000) @NotNull public String rollback = "";
  @Size(max=2000) @NotNull public String unitTestEvidence = "";
  @Pattern(regexp="Unknown|Yes|No|N/A") @NotNull public String packaged = "Unknown";
  @Size(max=2000) @NotNull public String packageEvidence = "";
 }
 public static class Impact {
  @NotBlank @Size(max=100) @NotNull public String componentId;
  @NotBlank @Size(max=120) @NotNull public String instrument;
  @NotBlank @Size(max=120) @NotNull public String module;
  @NotBlank @Size(max=200) @NotNull public String flow;
  @Size(max=4000) @NotNull public String reason = "";
  public boolean required = true;
  @Size(max=2000) @NotNull public String exclusion = "";
  @Size(max=2000) @NotNull public String testIds = "";
  @Size(max=200) @NotNull public String owner = "";
  @Pattern(regexp="Not run|Passed|Failed|Blocked|Excluded") @NotNull public String result = "Not run";
  @Size(max=4000) @NotNull public String evidence = "";
 }
 public static class Deployment {
  @NotBlank @Size(max=120) @NotNull public String environment;
  @NotBlank @Size(max=100) @NotNull public String componentId;
  @Size(max=200) @NotNull public String attemptId = "";
  @Size(max=200) @NotNull public String packageRevision = "";
  @Size(max=1000) @NotNull public String beforeVersion = "";
  @Size(max=1000) @NotNull public String expectedVersion = "";
  @Size(max=1000) @NotNull public String actualVersion = "";
  @Pattern(regexp="Pending|Matched|Missing|Mismatch|Failed|Rolled back") @NotNull public String status = "Pending";
  @Size(max=200) @NotNull public String verifier = "";
  @Size(max=100) @NotNull public String verifiedAt = "";
  @Size(max=4000) @NotNull public String evidence = "";
  @Size(max=4000) @NotNull public String backupReference = "";
  @Size(max=4000) @NotNull public String postDeployment = "";
 }
 public static class Check {
  @NotBlank @Size(max=100) @NotNull public String id;
  @NotBlank @Size(max=500) @NotNull public String label;
  @Pattern(regexp="Unknown|Yes|No|N/A") @NotNull public String result = "Unknown";
  @Size(max=4000) @NotNull public String evidence = "";
 }
 public record ConfigEnvelope(long revision, @NotNull @Valid Configuration data) {}
 public record SaveRequest(@NotNull @Valid ChangeForm data, @PositiveOrZero long version) {}
 public record ChangeEnvelope(long id, long version, String createdAt, String updatedAt, ChangeForm data) {}
 public record AuditEntry(long version, String recordedAt, String actor) {}
 public record ImpactRequest(@NotNull @Size(max=300) List<@NotBlank String> componentIds) {}
 public record ImpactPreview(long catalogueRevision, List<@NotNull Impact> impacts) {}
}
