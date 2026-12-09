package ru.fit231.lab5.domain

data class Account(val user: User, val passwordHash: String?)

interface AccountRepositoryPort {
    fun findAccountByEmail(email: String): Account?
    fun existsByEmail(email: String): Boolean
    fun createAccount(account: Account): User
}
