package ru.tis

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class TechItemServiceApplication

fun main(args: Array<String>) {
	runApplication<TechItemServiceApplication>(*args)
}
