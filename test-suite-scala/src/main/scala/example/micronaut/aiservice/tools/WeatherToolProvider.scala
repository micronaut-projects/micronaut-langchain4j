package example.micronaut.aiservice.tools

import dev.langchain4j.agent.tool.ToolSpecification
import dev.langchain4j.service.tool.{ToolExecutor, ToolProvider, ToolProviderRequest, ToolProviderResult}
import jakarta.inject.{Named, Singleton}

@Singleton
@Named("weather") // <1>
class WeatherToolProvider extends ToolProvider:

  private val forecast = ToolSpecification.builder()
    .name("forecast")
    .description("Returns the weather forecast")
    .build()

  private val forecastExecutor: ToolExecutor = (toolRequest, memoryId) => "sunny"

  override def provideTools(request: ToolProviderRequest): ToolProviderResult = // <2>
    ToolProviderResult.builder()
      .add(forecast, forecastExecutor)
      .build()
