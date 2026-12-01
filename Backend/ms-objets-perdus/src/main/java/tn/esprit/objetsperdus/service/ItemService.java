package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.repository.ItemRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ItemService {

    private final ItemRepository repository;

    public ItemService(ItemRepository repository) {
        this.repository = repository;
    }

    public Item create(Item item) {
        item.setId(null);
        item.setStatus(ItemStatus.OPEN);
        item.setExpiresAt(LocalDateTime.now().plusDays(90));
        return repository.save(item);
    }

    public List<Item> findAll(ItemType type, ItemStatus status) {
        if (type != null && status != null) return repository.findByTypeAndStatus(type, status);
        if (type != null) return repository.findByType(type);
        if (status != null) return repository.findByStatus(status);
        return repository.findAll();
    }

    public Item findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found: " + id));
    }

    public Item update(String id, Item data) {
        Item item = findById(id);
        item.setType(data.getType());
        item.setTitle(data.getTitle());
        item.setDescription(data.getDescription());
        item.setCategory(data.getCategory());
        item.setAttributes(data.getAttributes());
        item.setPlaceText(data.getPlaceText());
        item.setRoomId(data.getRoomId());
        item.setEventDate(data.getEventDate());
        item.setPhotoRef(data.getPhotoRef());
        item.setVerificationQuestion(data.getVerificationQuestion());
        if (data.getStatus() != null) item.setStatus(data.getStatus());
        return repository.save(item);
    }

    public void delete(String id) {
        repository.delete(findById(id));
    }
}