package com.aiagent.client.domain.service

import com.aiagent.client.domain.model.FileNode
import com.aiagent.client.domain.model.FileNodeImpl
import com.aiagent.client.domain.model.FolderNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Сервис управления виртуальной файловой системой в памяти
 */
@Singleton
class VirtualFileSystem @Inject constructor() {
    
    private val _root = FolderNode("")
    private val _currentDirectory = MutableStateFlow<FolderNode>(_root)
    private val _fileTree = MutableStateFlow<List<FileNode>>(emptyList())
    
    val currentDirectory: StateFlow<FolderNode> = _currentDirectory.asStateFlow()
    val fileTree: StateFlow<List<FileNode>> = _fileTree.asStateFlow()
    
    init {
        updateFileTree()
    }
    
    /**
     * Создать файл по указанному пути
     */
    fun createFile(path: String, content: String = ""): Result<Unit> {
        return try {
            val resolvedPath = resolvePath(path)
            val (parentDir, fileName) = getParentAndName(resolvedPath)
            
            if (parentDir == null) {
                return Result.failure(IllegalArgumentException("Неверный путь: $path"))
            }
            
            if (parentDir.hasChild(fileName)) {
                return Result.failure(IllegalArgumentException("Файл уже существует: $fileName"))
            }
            
            val fileNode = FileNodeImpl(fileName, parentDir, content)
            parentDir.addChild(fileNode)
            updateFileTree()
            Timber.d("Файл создан: ${fileNode.path}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка создания файла: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Создать папку по указанному пути
     */
    fun createFolder(path: String): Result<Unit> {
        return try {
            val resolvedPath = resolvePath(path)
            val (parentDir, folderName) = getParentAndName(resolvedPath)
            
            if (parentDir == null) {
                return Result.failure(IllegalArgumentException("Неверный путь: $path"))
            }
            
            if (parentDir.hasChild(folderName)) {
                return Result.failure(IllegalArgumentException("Папка уже существует: $folderName"))
            }
            
            val folderNode = FolderNode(folderName, parentDir)
            parentDir.addChild(folderNode)
            updateFileTree()
            Timber.d("Папка создана: ${folderNode.path}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка создания папки: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Удалить файл или папку
     */
    fun delete(path: String): Result<Unit> {
        return try {
            val node = getNode(resolvePath(path))
            if (node == null || node.parent == null) {
                return Result.failure(IllegalArgumentException("Нельзя удалить корневую директорию"))
            }
            
            node.parent.removeChild(node.name)
            updateFileTree()
            Timber.d("Удалено: ${node.path}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка удаления: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Прочитать содержимое файла
     */
    fun readFile(path: String): Result<String> {
        return try {
            val node = getNode(resolvePath(path))
            if (node is FileNodeImpl) {
                Result.success(node.content)
            } else {
                Result.failure(IllegalArgumentException("Это не файл: $path"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка чтения файла: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Записать содержимое в файл
     */
    fun writeFile(path: String, content: String): Result<Unit> {
        return try {
            val node = getNode(resolvePath(path))
            if (node is FileNodeImpl) {
                node.updateContent(content)
                updateFileTree()
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Это не файл: $path"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка записи файла: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Получить список файлов в директории
     */
    fun listDir(path: String = "."): Result<List<FileNode>> {
        return try {
            val dir = if (path == "." || path.isEmpty()) {
                _currentDirectory.value
            } else {
                getNode(resolvePath(path)) as? FolderNode
            }
            
            if (dir != null) {
                Result.success(dir.children.values.toList())
            } else {
                Result.failure(IllegalArgumentException("Директория не найдена: $path"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка списка файлов: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Сменить текущую директорию
     */
    fun changeDirectory(path: String): Result<Unit> {
        return try {
            val targetDir = when {
                path == ".." -> _currentDirectory.value.parent ?: _root
                path == "/" || path.isEmpty() -> _root
                else -> {
                    val node = getNode(resolvePath(path))
                    node as? FolderNode
                }
            }
            
            if (targetDir != null) {
                _currentDirectory.value = targetDir
                updateFileTree()
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Директория не найдена: $path"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка смены директории: $path")
            Result.failure(e)
        }
    }
    
    /**
     * Получить полный путь к текущей директории
     */
    fun getCurrentPath(): String = _currentDirectory.value.path
    
    /**
     * Получить все файлы рекурсивно для экспорта
     */
    fun getAllFiles(): List<FileNodeImpl> {
        val files = mutableListOf<FileNodeImpl>()
        collectFiles(_root, files)
        return files
    }
    
    private fun collectFiles(node: FolderNode, files: MutableList<FileNodeImpl>) {
        node.children.values.forEach { child ->
            when (child) {
                is FileNodeImpl -> files.add(child)
                is FolderNode -> collectFiles(child, files)
            }
        }
    }
    
    private fun updateFileTree() {
        _fileTree.value = _currentDirectory.value.children.values.toList()
    }
    
    private fun resolvePath(path: String): String {
        return if (path.startsWith("/")) {
            path
        } else {
            val currentPath = _currentDirectory.value.path
            if (currentPath == "/") "/$path" else "$currentPath/$path"
        }.normalizePath()
    }
    
    private fun String.normalizePath(): String {
        val parts = split("/").filter { it.isNotEmpty() && it != "." }
        val result = mutableListOf<String>()
        for (part in parts) {
            if (part == "..") {
                if (result.isNotEmpty()) result.removeAt(result.lastIndex)
            } else {
                result.add(part)
            }
        }
        return "/" + result.joinToString("/")
    }
    
    private fun getParentAndName(path: String): Pair<FolderNode?, String> {
        val normalized = path.trim('/')
        if (normalized.isEmpty()) {
            return Pair(null, "")
        }
        
        val lastSlash = normalized.lastIndexOf('/')
        return if (lastSlash >= 0) {
            val parentPath = "/" + normalized.substring(0, lastSlash)
            val name = normalized.substring(lastSlash + 1)
            Pair(getNode(parentPath) as? FolderNode, name)
        } else {
            Pair(_currentDirectory.value, normalized)
        }
    }
    
    private fun getNode(path: String): FileNode? {
        val normalized = path.trim('/')
        if (normalized.isEmpty()) return _root
        
        var current: FolderNode = _root
        val parts = normalized.split("/")
        
        for ((index, part) in parts.withIndex()) {
            if (part.isEmpty()) continue
            val child = current.getChild(part)
            if (child == null) return null
            if (index == parts.lastIndex) return child
            if (child is FolderNode) {
                current = child
            } else {
                return null
            }
        }
        return current
    }
}
