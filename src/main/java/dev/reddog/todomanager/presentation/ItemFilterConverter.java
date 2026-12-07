package dev.reddog.todomanager.presentation;

import java.util.Locale;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
class ItemFilterConverter implements Converter<String, ItemFilter> {

  @Override
  public ItemFilter convert(String source) {
    return ItemFilter.valueOf(source.toUpperCase(Locale.ROOT));
  }
}
