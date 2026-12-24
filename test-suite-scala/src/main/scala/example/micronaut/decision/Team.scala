package example.micronaut.decision

import dev.langchain4j.model.output.structured.Description

enum Team extends java.lang.Enum[Team]:
  @Description(Array("Payments, invoices and refunds")) // <1>
  case BILLING

  @Description(Array("Problems using the product, crashes and errors"))
  case SUPPORT
