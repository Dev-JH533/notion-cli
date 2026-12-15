package dev.notioncli.convert;

import java.util.List;

public record ConversionResult(String html, List<ImageRef> images, List<String> warnings) {
}
