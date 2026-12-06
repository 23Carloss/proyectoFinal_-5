package gonzalez.carlos.myapplication.data

object ClothingCategories {
    val all = listOf("Camisas", "Pantalones", "Vestidos", "Faldas", "Abrigos", "Zapatos", "Accesorios")

    fun canonical(value: String): String = when (value.trim().lowercase()) {
        "camisa", "camisas", "playera", "playeras", "camiseta", "camisetas", "top", "tops" -> "Camisas"
        "pantalon", "pantalón", "pantalones", "jeans", "shorts" -> "Pantalones"
        "vestido", "vestidos" -> "Vestidos"
        "falda", "faldas" -> "Faldas"
        "abrigo", "abrigos", "chaqueta", "chaquetas", "chamarra", "chamarras", "saco", "sacos" -> "Abrigos"
        "zapato", "zapatos", "calzado", "tenis", "botas", "sandalias" -> "Zapatos"
        "accesorio", "accesorios", "bolsa", "bolsas", "gorra", "gorras", "reloj" -> "Accesorios"
        else -> value.trim()
    }
}
