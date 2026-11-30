---
minutes: 20
difficulty: 1
tags:
  - design-patterns
  - creational
---
# Factory Method Pattern

> Define an interface for creating an object, but let subclasses decide which class to instantiate.

## 🎯 Intent

The Factory Method pattern provides an interface for creating objects in a superclass, but allows subclasses to alter the type of objects that will be created.

## 📊 Class Diagram

```mermaid
classDiagram
    class Creator {
        <<abstract>>
        +factoryMethod()* Product
        +someOperation() void
    }
    
    class ConcreteCreatorA {
        +factoryMethod() Product
    }
    
    class ConcreteCreatorB {
        +factoryMethod() Product
    }
    
    class Product {
        <<interface>>
        +operation() void
    }
    
    class ConcreteProductA {
        +operation() void
    }
    
    class ConcreteProductB {
        +operation() void
    }
    
    Creator <|-- ConcreteCreatorA
    Creator <|-- ConcreteCreatorB
    Product <|.. ConcreteProductA
    Product <|.. ConcreteProductB
    
    ConcreteCreatorA ..> ConcreteProductA : creates
    ConcreteCreatorB ..> ConcreteProductB : creates
    Creator --> Product : uses
```

**Key Points:**
- **Creator** declares the factory method that returns Product objects
- **ConcreteCreators** override factory method to return specific product
- **Product** defines interface for objects the factory method creates
- Defers instantiation to subclasses

## 📋 Quick Reference

| Aspect | Description |
|--------|-------------|
| **Type** | Creational |
| **Also Known As** | Virtual Constructor |
| **Complexity** | ⭐⭐ |
| **Frequency of Use** | High |

## ✅ When to Use

- Don't know exact types of objects in advance
- Want to provide a way to extend internal components
- Want to save system resources by reusing existing objects
- Framework needs to standardize architectural model

## 💡 Real-World Examples

- **Logging Frameworks**: Create different loggers
- **GUI Frameworks**: Platform-specific widgets
- **Document Processing**: Different document types
- **Payment Processing**: Different payment methods

## 📁 Implementations

| Version | Description | Location | Status |
|---------|-------------|----------|--------|
| v1-basic | Notification factory (`Email`, `SMS`, `Push`) | [Java](./java/v1-basic/) / [Python](./python/v1-basic/) | ✅ ([Java test](./java/tests/FactoryMethodTest.java) / [Python test](./python/tests/test_factory_method.py)) |
| v2-variant | Parameterized vehicle factory (`Car`, `Motorcycle`, `Truck`) | [Java](./java/v2-variant/) / [Python](./python/v2-variant/) | Missing Java and Python tests |
| v3-advanced | Registry-based payment processor factory with runtime registration | [Java](./java/v3-advanced/) / [Python](./python/v3-advanced/) | Missing Java and Python tests |

## 🔗 Related Patterns

- **Abstract Factory**: Often implemented with Factory Methods
- **Template Method**: Factory Method is often called within Template Method
- **Prototype**: Alternative when subclassing is impractical

---

[← Back to Creational Patterns](../README.md)
