package com.sunsheen.jfids.hkac.serializer;

import org.codehaus.jackson.JsonGenerator;
import org.codehaus.jackson.JsonProcessingException;
import org.codehaus.jackson.map.JsonSerializer;
import org.codehaus.jackson.map.SerializerProvider;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class CustomDateSerializer extends JsonSerializer<Long>{
  static SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

  @Override
  public void serialize(Long value, JsonGenerator generator, SerializerProvider provider)
          throws IOException, JsonProcessingException {
    generator.writeString(format.format(new Date(value)));
  }

}