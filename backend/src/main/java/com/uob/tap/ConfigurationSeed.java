package com.uob.tap;
import com.uob.tap.Models.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.List;
@Component
public class ConfigurationSeed implements ApplicationRunner {
 private final JdbcTemplate jdbc; private final RecordStore store;
 public ConfigurationSeed(JdbcTemplate jdbc,RecordStore store){this.jdbc=jdbc;this.store=store;}
 public void run(ApplicationArguments args) {
  if(jdbc.queryForObject("SELECT COUNT(*) FROM app_configuration",Integer.class)>0)return;
  var config=new Configuration();
  config.instruments=List.of("Bonds","Equities","Funds");
  config.modules=List.of("Order management","Client profile","Portfolio","Interfaces","Reporting");
  config.environments=List.of("SIT","UAT","Production");
  config.componentTypes=List.of("Profile","Screen / WUI","Format","Meta Dictionary / UDF","Script / rule",
   "Workflow","Reference data","Instrument configuration","Shared library","Interface / API","Report / extract","Batch job","Database script","Entitlement","Environment parameter");
  var profile=new Models.Component();profile.id="example-shared-profile";profile.name="EXAMPLE_SHARED_PROFILE";
  profile.type="Profile";profile.module="Order management";profile.owner="Configure the actual owner";profile.shared=true;
  for(String instrument:config.instruments){var consumer=new Consumer();consumer.instrument=instrument;consumer.module="Order management";
   consumer.flow="Order validation";consumer.evidence="Illustrative only - replace with verified TAP dependency evidence";profile.consumers.add(consumer);}
  config.components.add(profile);
  jdbc.update("INSERT INTO app_configuration(id,revision,payload) VALUES(1,1,?)",store.json(config));
 }
}
