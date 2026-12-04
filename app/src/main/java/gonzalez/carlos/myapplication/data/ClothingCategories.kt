package gonzalez.carlos.myapplication.data

object ClothingCategories {
    val all = listOf("Camisas", "Pantalones", "Zapatos", "Accesorios")

    fun canonical(value: String): String = when (value.trim().lowercase()) {
        "camisa", "camisas", "playera", "playeras", "camiseta", "camisetas", "chaqueta", "chaquetas", "vestido", "vestidos" -> "Camisas"
        "pantalon", "pantalón", "pantalones" -> "Pantalones"
        "zapato", "zapatos", "calzado" -> "Zapatos"
        "accesorio", "accesorios" -> "Accesorios"
        else -> value.trim()
    }
}
