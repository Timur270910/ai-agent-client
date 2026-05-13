package com.aiagent.client.domain.model

/**
 * Базовый узел виртуальной файловой системы
 */
sealed class FileNode(val name: String, val parent: FolderNode?) {
    abstract val path: String
    abstract var lastModified: Long
}

/**
 * Файл в виртуальной файловой системе
 */
class FileNodeImpl(
    name: String,
    parent: FolderNode?,
    var content: String = "",
    override var lastModified: Long = System.currentTimeMillis()
) : FileNode(name, parent) {
    
    override val path: String
        get() = buildString {
            if (parent != null) {
                append(parent.path)
                if (parent.path != "/") append("/")
            } else {
                append("/")
            }
            append(name)
        }
    
    fun updateContent(newContent: String) {
        content = newContent
        lastModified = System.currentTimeMillis()
    }
}

/**
 * Папка в виртуальной файловой системе
 */
class FolderNode(
    name: String,
    parent: FolderNode? = null,
    override var lastModified: Long = System.currentTimeMillis()
) : FileNode(name, parent) {
    
    private val _children = mutableMapOf<String, FileNode>()
    val children: Map<String, FileNode> get() = _children
    
    override val path: String
        get() = buildString {
            if (parent != null) {
                append(parent.path)
                if (parent.path != "/") append("/")
            } else {
                append("/")
            }
            if (name.isNotEmpty()) append(name)
        }
    
    fun addChild(node: FileNode) {
        _children[node.name] = node
        lastModified = System.currentTimeMillis()
    }
    
    fun removeChild(name: String) {
        _children.remove(name)
        lastModified = System.currentTimeMillis()
    }
    
    fun getChild(name: String): FileNode? = _children[name]
    
    fun hasChild(name: String): Boolean = _children.containsKey(name)
}
