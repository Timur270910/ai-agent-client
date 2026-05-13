package com.aiagent.client.domain.service

import com.aiagent.client.domain.model.FileNodeImpl
import com.aiagent.client.domain.model.FolderNode
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Интерпретатор команд виртуальной консоли
 * Поддерживает команды: ls, mkdir, touch, cat, rm, cd
 */
@Singleton
class CommandInterpreter @Inject constructor(
    private val virtualFileSystem: VirtualFileSystem
) {
    
    /**
     * Выполнить команду и вернуть результат
     */
    fun execute(command: String): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return ""
        }
        
        Timber.d("Выполнение команды: $command")
        
        val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)
        
        return try {
            when (cmd) {
                "ls" -> executeLs(args)
                "mkdir" -> executeMkdir(args)
                "touch" -> executeTouch(args)
                "cat" -> executeCat(args)
                "rm" -> executeRm(args)
                "cd" -> executeCd(args)
                "pwd" -> executePwd()
                "help" -> executeHelp()
                else -> "Неизвестная команда: $cmd. Введите 'help' для списка команд."
            }
        } catch (e: Exception) {
            "Ошибка: ${e.message ?: e.toString()}"
        }
    }
    
    private fun executeLs(args: List<String>): String {
        val path = args.firstOrNull() ?: "."
        val result = virtualFileSystem.listDir(path)
        
        return result.fold(
            onSuccess = { files ->
                if (files.isEmpty()) {
                    "Папка пуста"
                } else {
                    buildString {
                        files.forEach { node ->
                            val type = if (node is FolderNode) "d" else "-"
                            appendLine("$type ${node.name}")
                        }
                    }.trimEnd()
                }
            },
            onFailure = { error ->
                "Ошибка: ${error.message}"
            }
        )
    }
    
    private fun executeMkdir(args: List<String>): String {
        if (args.isEmpty()) {
            return "Использование: mkdir <имя_папки>"
        }
        
        val name = args.first()
        return virtualFileSystem.createFolder(name).fold(
            onSuccess = { "Папка '$name' создана" },
            onFailure = { error -> "Ошибка: ${error.message}" }
        )
    }
    
    private fun executeTouch(args: List<String>): String {
        if (args.isEmpty()) {
            return "Использование: touch <имя_файла>"
        }
        
        val name = args.first()
        return virtualFileSystem.createFile(name).fold(
            onSuccess = { "Файл '$name' создан" },
            onFailure = { error -> "Ошибка: ${error.message}" }
        )
    }
    
    private fun executeCat(args: List<String>): String {
        if (args.isEmpty()) {
            return "Использование: cat <имя_файла>"
        }
        
        val name = args.first()
        return virtualFileSystem.readFile(name).fold(
            onSuccess = { content ->
                if (content.isEmpty()) "(пустой файл)" else content
            },
            onFailure = { error -> "Ошибка: ${error.message}" }
        )
    }
    
    private fun executeRm(args: List<String>): String {
        if (args.isEmpty()) {
            return "Использование: rm <имя>"
        }
        
        val name = args.first()
        return virtualFileSystem.delete(name).fold(
            onSuccess = { "'$name' удалён" },
            onFailure = { error -> "Ошибка: ${error.message}" }
        )
    }
    
    private fun executeCd(args: List<String>): String {
        val path = args.firstOrNull() ?: "/"
        return virtualFileSystem.changeDirectory(path).fold(
            onSuccess = { "Переход в: ${virtualFileSystem.getCurrentPath()}" },
            onFailure = { error -> "Ошибка: ${error.message}" }
        )
    }
    
    private fun executePwd(): String {
        return virtualFileSystem.getCurrentPath()
    }
    
    private fun executeHelp(): String {
        return """
Доступные команды:
  ls [путь]       - Список файлов в директории
  mkdir <имя>     - Создать папку
  touch <имя>     - Создать пустой файл
  cat <имя>       - Показать содержимое файла
  rm <имя>        - Удалить файл или папку
  cd [путь]       - Сменить директорию (.. для возврата, / для корня)
  pwd             - Показать текущую директорию
  help            - Показать эту справку
""".trimIndent()
    }
}
