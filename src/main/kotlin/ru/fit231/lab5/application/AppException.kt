package ru.fit231.lab5.application

sealed class AppException(message: String) : RuntimeException(message)

class InvalidPasswordException(message: String) : AppException(message)

class NotFoundException(resource: String, id: Long) : AppException("$resource with id=$id not found")

class AlreadyExistsException(message: String) : AppException(message)

class InvalidOrderStateException(message: String) : AppException(message)

class InvalidOrderException(val field: String, message: String) : AppException(message)
