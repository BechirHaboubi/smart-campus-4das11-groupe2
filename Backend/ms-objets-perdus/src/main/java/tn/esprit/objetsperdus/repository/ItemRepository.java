package tn.esprit.objetsperdus.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.ItemType;

import java.util.List;

public interface ItemRepository extends MongoRepository<Item, String> {

    List<Item> findByType(ItemType type);

    List<Item> findByStatus(ItemStatus status);

    List<Item> findByTypeAndStatus(ItemType type, ItemStatus status);
}